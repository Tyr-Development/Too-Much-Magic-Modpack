package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Preserves early legacy reaction positions and cancellation boundaries. */
final class CombatRuntime {
    private CombatRuntime(){}
    static void arrowImpact(ServerPlayer p,ProjectileImpactEvent e){
        if(e.isCanceled())return;
        EffectHandlers.dispatch(p,EffectHandlers.ARROW_REACTION,(h,f,r)->{if(!e.isCanceled())h.projectileImpact(p,e,f,r);});
    }
    static void incoming(LivingIncomingDamageEvent e){
        if(e.getEntity() instanceof ServerPlayer p)
            EffectHandlers.dispatch(p,EffectHandlers.EARLY_DAMAGE,(h,f,r)->{if(!e.isCanceled())h.incoming(p,e,f,r);});
    }
    static boolean interact(ServerPlayer p,PlayerInteractEvent.EntityInteract e){
        EffectHandlers.dispatch(p,EffectHandlers.EARLY_INTERACTION,(h,f,r)->{if(!e.isCanceled())h.entityInteract(p,e,f,r);});
        return e.isCanceled();
    }
}
