package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules;
import io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules.Rule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Client prediction only. Server break, loot and XP authorization remain unchanged. */
public final class MiningPrediction {
    private MiningPrediction(){}
    public static String encode(ServerPlayer player){
        if(!player.isAlive()||player.isCreative()||player.isSpectator()||NewbieMode.isNewbie(player))return "";
        var rules=new ArrayList<Rule>();
        try{
            for(var a:EffectRuntime.active(player)){
                var fx=a.effect();
                switch(fx.type()){
                    case "break_speed" -> {
                        // Provider-specific form predicates are not represented by this projection.
                        if(!fx.params().containsKey("native_mining"))
                            rules.add(new Rule("speed",fx.selector(),"",fx.amountPerRank()*a.rank(),fx.emptyHand(),fx.unarmored()));
                    }
                    case "break_speed_flat" -> {
                        String mode=fx.params().getOrDefault("native_mining","");
                        if(mode.isEmpty()||mode.equals("dragon_claw"))
                            rules.add(new Rule("flat",fx.selector(),mode,fx.amountPerRank()*a.rank(),fx.emptyHand(),fx.unarmored()));
                    }
                    case "native_harvest" -> {
                        if(ToolForms.usable(player))rules.add(new Rule("native",fx.selector(),fx.params().get("tool"),0,true,fx.unarmored(),fx.params().getOrDefault("exclude_selectors","")));
                    }
                    case "native_speed_floor" -> {
                        if(ToolForms.usable(player))rules.add(speedRule(fx));
                    }
                    case "harvest_tier" -> rules.add(new Rule("tier",fx.selector(),"",Math.min(fx.tier(),a.rank()),fx.emptyHand(),fx.unarmored()));
                }
            }
            return MiningPredictionRules.encode(rules);
        }catch(IllegalArgumentException invalid){
            // Fail closed only for the prediction; the authoritative effects still work.
            return "";
        }
    }
    private static Rule speedRule(io.github.heatwaveqc.tyr.progression.model.Definition.Effect fx){
        return new Rule("native_speed",fx.selector(),fx.params().get("tool"),
            Double.parseDouble(fx.params().get("floor")),true,true);
    }
    /** Same native-tool check and bounded floor on both logical sides; no permission or item action. */
    private static void applyFloor(PlayerEvent.BreakSpeed event,List<Rule> rules){
        Player player=event.getEntity();
        if(event.isCanceled()||!player.getAbilities().mayBuild||player.isCreative()||player.isSpectator()||event.getNewSpeed()<=0)return;
        for(var rule:rules){
            if(!rule.kind().equals("native_speed")||!rule.eligible(player.getMainHandItem().isEmpty(),unarmored(player))
                ||!Selectors.block(rule.selector(),event.getState()))continue;
            var tool=NativeHarvest.representative(rule.tool());
            if(!tool.isEmpty()&&tool.isCorrectToolForDrops(event.getState())
                &&tool.getDestroySpeed(event.getState())>=rule.amount())
                event.setNewSpeed((float)Math.max(event.getNewSpeed(),rule.amount()));
        }
    }
    static void serverFloor(ServerPlayer player,PlayerEvent.BreakSpeed event){
        if(!ToolForms.usable(player))return;
        var rules=ActiveEffects.type(player,"native_speed_floor").stream()
            .map(a->speedRule(a.effect())).toList();
        applyFloor(event,rules);
    }
    private static boolean unarmored(Player player){
        for(ItemStack stack:player.getArmorSlots())if(!stack.isEmpty())return false;
        return true;
    }
    public static void breakSpeed(PlayerEvent.BreakSpeed event){
        Player player=event.getEntity();
        if(!player.level().isClientSide())return;
        List<Rule> rules=ClientPowerSnapshot.mining(player);
        double scale=MiningPredictionRules.scale(rules,s->Selectors.block(s,event.getState()),
            player.getMainHandItem().isEmpty(),unarmored(player));
        double flat=0;
        for(var rule:rules){
            if(!rule.kind().equals("flat")||!rule.eligible(player.getMainHandItem().isEmpty(),unarmored(player))||
                !Selectors.block(rule.selector(),event.getState()))continue;
            if(rule.tool().isEmpty()||io.github.heatwaveqc.tyr.progression.runtime.forms.DragonAttackContext.legalClawMining(player,event.getState()))
                flat+=rule.amount();
        }
        if(scale!=1||flat>0){
            double speed=Math.min(100000,Math.max(0,event.getNewSpeed()*scale));
            if(flat>0&&speed>0)speed=io.github.heatwaveqc.tyr.progression.foundation.NativeSpecialtyMath.speed(speed,1,flat);
            event.setNewSpeed((float)speed);
        }
        applyFloor(event,rules);
    }
    public static boolean correctTool(Player player,BlockState state){
        if(!player.level().isClientSide())return false;
        boolean empty=player.getMainHandItem().isEmpty(),bare=unarmored(player);
        for(var rule:ClientPowerSnapshot.mining(player)){
            if(!rule.eligible(empty,bare)||!Selectors.block(rule.selector(),state))continue;
            if(rule.kind().equals("native")&&player.getAbilities().mayBuild&&NativeHarvest.correct(rule.tool(),state,rule.exclusions()))return true;
            if(rule.kind().equals("tier")&&rule.amount()>=EffectRuntime.requiredTier(state))return true;
        }
        return false;
    }
    public static void harvest(PlayerEvent.HarvestCheck event){
        if(correctTool(event.getEntity(),event.getTargetBlock()))event.setCanHarvest(true);
    }
}
