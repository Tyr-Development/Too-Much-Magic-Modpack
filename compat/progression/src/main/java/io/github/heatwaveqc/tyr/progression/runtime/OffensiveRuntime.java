package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.OffensivePolicy;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Late offensive settlement. */
final class OffensiveRuntime {
    private OffensiveRuntime(){}
    static void incoming(ServerPlayer p,LivingIncomingDamageEvent event){
        var settlement=new OffensivePolicy.DamageSettlement();
        EffectHandlers.dispatchLocated(p,EffectHandlers.OFFENSIVE_DAMAGE,(h,a)->{
            if(CombatMatch.match(p,event.getEntity(),event.getSource(),a.effect()))
                settlement.contribute(h.offensiveMultiplier(p,event,a.id(),a.rank()));
        });
        if(settlement.changes())event.setAmount(settlement.amount(event.getAmount()));
    }
}
