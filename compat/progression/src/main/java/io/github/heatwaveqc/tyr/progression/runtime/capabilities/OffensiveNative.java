package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.OffensivePolicy;
import io.github.heatwaveqc.tyr.progression.runtime.HitStreakRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.ProcRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Native linkage is delayed until execution. Matching is owned by the host. */
final class OffensiveNative {
    private OffensiveNative(){}
    static double critical(ServerPlayer p,String occurrence,int rank,OffensivePolicy.Critical c){
        return ProcRuntime.roll(p,occurrence,c.proc().cooldown(),c.chance(rank))?c.multiplier():1;
    }
    static double lowHealth(ServerPlayer p,int rank,OffensivePolicy.LowHealth c){
        // Preserve float division as in the former native expression.
        return c.multiplier(p.getHealth()/Math.max(1,p.getMaxHealth()),rank);
    }
    static double backstab(ServerPlayer p,LivingIncomingDamageEvent e,int rank,OffensivePolicy.Backstab c){
        if(e.getSource().getDirectEntity()!=p)return 1;
        var target=e.getEntity();var look=target.getLookAngle();
        return c.multiplier(true,p.getX()-target.getX(),p.getZ()-target.getZ(),look.x,look.z,rank);
    }
    static double streak(ServerPlayer p,LivingIncomingDamageEvent e,String occurrence,int rank,OffensivePolicy.HitStreak c){
        return c.multiplier(rank,HitStreakRuntime.count(p,occurrence,e.getEntity(),c));
    }
    static void credit(ServerPlayer p,LivingDamageEvent.Post e,String occurrence,OffensivePolicy.HitStreak c){
        HitStreakRuntime.credit(p,occurrence,e.getEntity(),c);
    }
}
