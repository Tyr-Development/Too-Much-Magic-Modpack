package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.HarvestDropReceipt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDrownEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Fluid-specific respiration and post-cancellation routing of a real native harvest. */
public final class FluidHarvestEffects {
    private FluidHarvestEffects(){}
    private static final class Frame {
        final HarvestDropReceipt<ServerPlayer,ServerLevel,BlockPos> receipt;
        final boolean routing;
        boolean confirmed;
        Frame(ServerPlayer p,ServerLevel level,BlockPos pos,boolean routing){
            receipt=new HarvestDropReceipt<>(p,level,pos.immutable());
            this.routing=routing;
        }
    }
    private static final ThreadLocal<Frame> HARVEST=new ThreadLocal<>();
    private static boolean usable(ServerPlayer p){
        var server=p.getServer();
        return server!=null&&server.isSameThread()&&server.getPlayerList().getPlayer(p.getUUID())==p
            &&p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p);
    }
    private static boolean breathing(ServerPlayer p){
        if(!usable(p)||p.getEyeInFluidType().isAir())return false;
        for(var a:ActiveEffects.type(p,"fluid_breathing")){
            var fx=a.effect();
            if(fx.type().equals("fluid_breathing")&&p.isEyeInFluid(TagKey.create(Registries.FLUID,
                ResourceLocation.parse(fx.selector().substring(1)))))return true;
        }
        return false;
    }
    public static void breathe(LivingBreatheEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&breathing(p)){
            // Do not change native capacity or refill: preserve fluid transitions and native swim ranks.
            event.setConsumeAirAmount(0);
        }
    }
    public static void drown(LivingDrownEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&breathing(p))event.setCanceled(true);
    }
    private static boolean routes(ServerPlayer p,BlockState state){
        return usable(p)&&ActiveEffects.type(p,"harvest_to_inventory").stream().anyMatch(a->
            a.effect().type().equals("harvest_to_inventory")&&Selectors.block(a.effect().selector(),state));
    }
    /** Called only at native playerDestroy after actual legal removal and harvest permission. */
    public static void harvest(ServerPlayer p,ServerLevel level,BlockPos pos,BlockState state,Runnable original){
        var parent=HARVEST.get();
        // A nested harvest must not borrow a parent's receipt.
        Frame frame=usable(p)&&p.serverLevel()==level&&!SpellMiningScope.captures(level,pos)
            ?new Frame(p,level,pos,routes(p,state)):null;
        HARVEST.remove();
        try{
            if(frame!=null)HARVEST.set(frame);
            original.run();
        }finally{
            if(parent==null)HARVEST.remove();else HARVEST.set(parent);
        }
        if(frame!=null&&frame.confirmed&&usable(p)&&p.serverLevel()==level){
            var block=Selectors.blockBreak(state);
            io.github.heatwaveqc.tyr.progression.core.ProgressionApi.record(p,
                new io.github.heatwaveqc.tyr.progression.core.Signal("native_harvest_success",block.target(),block.tags()));
        }
    }
    /** Called after the final BlockDropsEvent cancellation check, before spawn/XP. */
    public static List<ItemEntity> route(BlockDropsEvent event,List<ItemEntity> drops){
        var frame=HARVEST.get();
        if(frame==null||event.isCanceled()||!(event.getBreaker() instanceof ServerPlayer p)
            ||p.serverLevel()!=event.getLevel()||!usable(p)
            ||drops.stream().noneMatch(drop->!drop.getItem().isEmpty())
            ||!frame.receipt.claim(p,event.getLevel(),event.getPos()))return drops;
        frame.confirmed=true;
        // An unlock caused by this harvest cannot route its own qualifying drops.
        if(!frame.routing||!routes(p,event.getState()))return drops;
        var remaining=new java.util.ArrayList<ItemEntity>(drops.size());
        var seen=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<ItemEntity,Boolean>());
        for(var drop:drops){
            if(!seen.add(drop))continue;
            var stack=drop.getItem().copy();
            if(stack.isEmpty())continue;
            // Vanilla inventory.add mutates the supplied stack to its uninserted remainder.
            p.getInventory().add(stack);
            if(!stack.isEmpty()){
                drop.setItem(stack);
                remaining.add(drop);
            }
        }
        // The event exposes a mutable list. Preserve its identity so downstream
        // code observes only the actual overflow, not a second copy of the loot.
        drops.clear();
        drops.addAll(remaining);
        return drops;
    }
}
