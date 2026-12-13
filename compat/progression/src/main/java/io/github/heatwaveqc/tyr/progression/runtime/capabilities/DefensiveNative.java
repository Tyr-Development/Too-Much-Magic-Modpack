package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.DefensivePolicy;
import io.github.heatwaveqc.tyr.progression.runtime.ProcRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class DefensiveNative {
    private DefensiveNative(){}
    static void deflect(ServerPlayer p,ProjectileImpactEvent event,String id,int rank,DefensivePolicy.Deflection config){
        if(event.isCanceled()||!(event.getProjectile() instanceof AbstractArrow arrow)
            ||arrow instanceof ThrownTrident
            ||!(arrow.getOwner() instanceof Monster hostile)||p.isAlliedTo(hostile))return;
        var velocity=arrow.getDeltaMovement();
        if(velocity.lengthSqr()<0.001||!Selectors.entity(config.selector(),hostile)
            ||p.getLookAngle().dot(velocity.normalize().scale(-1))<config.minFront())return;
        if(!ProcRuntime.roll(p,id,config.proc().cooldown(),config.chance(rank)))return;
        event.setCanceled(true);
        arrow.discard();
    }
    static void reflect(ServerPlayer p,LivingIncomingDamageEvent event,String id,int rank,DefensivePolicy.Reflection config){
        var src=event.getSource();
        if(event.isCanceled()||!(src.getEntity() instanceof Monster mob)||src.getDirectEntity()!=mob||!mob.isAlive()
            ||p.isAlliedTo(mob)
            ||src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))return;
        if(!Selectors.entity(config.selector(),mob)||!Selectors.damageSource(config.damageTag(),src))return;
        if(!ProcRuntime.roll(p,id,config.proc().cooldown(),config.chance(rank)))return;
        float reflected=config.damage(event.getAmount());
        event.setCanceled(true);
        if(reflected>0)mob.hurt(p.damageSources().magic(),reflected);
    }
}
