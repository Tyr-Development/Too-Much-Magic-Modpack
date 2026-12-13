package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Existing late mechanical combat preflight and cancellation boundaries. */
final class MechanicalCombatRuntime {
    private MechanicalCombatRuntime(){}
    static boolean usable(ServerPlayer p){return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p);}
    /** Neutralize a hostile vanilla arrow; no ammo, ownership transfer, or retaliatory damage. */
    public static void deflect(ServerPlayer p,net.neoforged.neoforge.event.entity.ProjectileImpactEvent event){
        if(event.isCanceled()||!usable(p)||!(event.getProjectile() instanceof AbstractArrow arrow)
            ||arrow instanceof net.minecraft.world.entity.projectile.ThrownTrident
            ||!(arrow.getOwner() instanceof Monster hostile)||p.isAlliedTo(hostile)||!AreaGuards.areaAllowed(p,hostile))return;
        if(arrow.getDeltaMovement().lengthSqr()<0.001)return;
        EffectHandlers.dispatchLocated(p,EffectHandlers.DEFENSIVE_PROJECTILE,(h,a)->{
            if(!event.isCanceled())h.defensiveProjectile(p,event,a.id(),a.rank());
        });
    }
    public static void incoming(LivingIncomingDamageEvent event){
        if(event.isCanceled()||event.getAmount()<=0)return;
        if(event.getEntity() instanceof ServerPlayer defender&&usable(defender)&&reflect(defender,event))return;
        if(!(event.getSource().getEntity() instanceof ServerPlayer p)||!usable(p))return;
        OffensiveRuntime.incoming(p,event);
    }
    private static boolean reflect(ServerPlayer p,LivingIncomingDamageEvent event){
        var src=event.getSource();
        if(!(src.getEntity() instanceof Monster mob)||src.getDirectEntity()!=mob||!mob.isAlive()||p.isAlliedTo(mob)||!AreaGuards.areaAllowed(p,mob)
            ||src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))return false;
        EffectHandlers.dispatchLocated(p,EffectHandlers.DEFENSIVE_DAMAGE,(h,a)->{
            if(!event.isCanceled())h.defensiveDamage(p,event,a.id(),a.rank());
        });
        return event.isCanceled();
    }

}
