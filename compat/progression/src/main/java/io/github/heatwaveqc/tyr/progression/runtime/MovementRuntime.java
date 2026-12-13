package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.MovementPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Native event settlement for the shared movement capability domain. */
final class MovementRuntime {
    private MovementRuntime(){}
    private static MovementPolicy.Contributions contributions(ServerPlayer player){
        var c=new MovementPolicy.Contributions();
        EffectHandlers.dispatch(player,EffectHandlers.MOVEMENT,(h,e,r)->h.contributeMovement(c,r));
        return c;
    }
    static boolean glideUnlocked(ServerPlayer player){return EffectRuntime.hasActive(player,"momentum_glide");}

    static void jump(ServerPlayer p){
        double factor=contributions(p).jumpFactor();
        if(factor==1||p.isCreative()||p.isSpectator())return;
        var speed=p.getDeltaMovement();
        p.setDeltaMovement(speed.x,speed.y*factor,speed.z);
        p.hurtMarked=true;
    }
    static void fall(ServerPlayer p,LivingFallEvent event){
        var c=contributions(p);
        if(c.fallReduction()>0&&!p.isCreative()&&!p.isSpectator())event.setDistance(c.fallDistance(event.getDistance()));
    }
    static void glide(ServerPlayer p){
        // Preserve short-circuit entitlement check and Newbie permission; the
        // propulsion mechanic is not conditional on a Monk effect being present.
        if(!p.isFallFlying()||!VirtualElytra.eligible(p)||p.isPassenger()||p.isInWater()||p.isInLava())return;
        var velocity=p.getDeltaMovement();
        var look=p.getLookAngle();
        MovementPolicy.glide(new MovementPolicy.Vector(velocity.x,velocity.y,velocity.z),
            new MovementPolicy.Vector(look.x,look.y,look.z),contributions(p).glideControl()).ifPresent(next->{
                p.setDeltaMovement(next.x(),next.y(),next.z());
                p.hurtMarked=true;
            });
    }
}
