package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.EquipmentPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Native harvesting precedence and one additive mining-speed settlement. */
public final class HarvestRuntime {
    private HarvestRuntime(){}
    public static void breakSpeed(PlayerEvent.BreakSpeed event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        var settlement=new EquipmentPolicy.MiningSettlement();
        EffectHandlers.dispatch(p,EffectHandlers.MINING_SPEED,(h,e,r)->settlement.contribute(h.miningBonus(p,event,e,r)));
        double flat=0;
        if(!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p))
            for(var a:ActiveEffects.type(p,"break_speed_flat")){
                var fx=a.effect();
                if(Selectors.block(fx.selector(),event.getState())&&io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext.mining(p,event.getState(),fx))
                    flat+=fx.amountPerRank()*a.rank();
            }
        if(settlement.changes()||flat>0){
            double speed=settlement.speed(event.getNewSpeed());
            if(flat>0&&speed>0)speed=io.github.heatwaveqc.tyr.progression.foundation.NativeSpecialtyMath.speed(speed,1,flat);
            event.setNewSpeed((float)speed);
        }
        MiningPrediction.serverFloor(p,event);
    }
    public static void harvest(PlayerEvent.HarvestCheck event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        BlockState state=event.getTargetBlock();int required=requiredTier(state);
        if(NativeHarvest.canHarvest(p,state)){event.setCanHarvest(true);return;}
        if(GildedMechanics.heldHarvest(p,state,required)){event.setCanHarvest(true);return;}
        boolean[] granted={false};
        EffectHandlers.dispatch(p,EffectHandlers.HARVEST_PERMISSION,(h,e,r)->{
            if(!granted[0])granted[0]=h.grantsHarvest(p,state,required,r);
        });
        if(granted[0])event.setCanHarvest(true);
    }
    static int requiredTier(BlockState state){
        if(state.is(BlockTags.NEEDS_DIAMOND_TOOL))return 3;
        if(state.is(BlockTags.NEEDS_IRON_TOOL))return 2;
        if(state.is(BlockTags.NEEDS_STONE_TOOL))return 1;
        return 0;
    }
}
