package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.AreaScheduler;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import java.util.ArrayList;

/** One native periodic budget and one separate late landing budget. */
final class AreaRuntime {
    private AreaRuntime(){}
    static void tick(ServerPlayer p){
        if(!MechanicalCombatRuntime.usable(p)||p.tickCount%5!=0)return;
        RegenerationRuntime.tick(p);
        PeriodicVitals.tick(p);
        var operations=new ArrayList<AreaScheduler.Operation>();
        EffectHandlers.dispatchLocated(p,EffectHandlers.PERIODIC_AREA,(h,a)->{
            var op=h.areaOperation(p,a.id(),a.rank());
            if(op!=null)operations.add(op);
        });
        AreaScheduler.periodic(p.tickCount,operations);
    }
    static void landing(LivingFallEvent event){
        if(event.isCanceled()||!(event.getEntity() instanceof ServerPlayer p)||!MechanicalCombatRuntime.usable(p)||p.isFallFlying())return;
        var operations=new ArrayList<AreaScheduler.Operation>();
        EffectHandlers.dispatchLocated(p,EffectHandlers.LANDING_AREA,(h,a)->{
            var op=h.landingOperation(p,event,a.id(),a.rank());
            if(op!=null)operations.add(op);
        });
        AreaScheduler.landing(operations);
    }
}
