package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ArsAffinityPower;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.foundation.SpellMagnitudeScope;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;

/** Capture only actual personal Explosion glyph execution. The one-use scope
 * is bound to the native ANExplosion before its start event, not to any
 * unrelated explosion or reentrant event callback. Never change radius. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.spell.effect.EffectExplosion",remap=false)
public abstract class ArsExplosionPotencyMixin {
    @WrapOperation(method="onResolve(Lnet/minecraft/world/phys/HitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="INVOKE",target="Lcom/hollingsworth/arsnouveau/common/spell/effect/EffectExplosion;explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Explosion$BlockInteraction;D)Lnet/minecraft/world/level/Explosion;"),
        require=0,remap=false)
    private Explosion tyr$scope(@Coerce Object glyph,Level level,Entity source,
        DamageSource damageSource,ExplosionDamageCalculator calculator,double x,double y,double z,
        float radius,boolean fire,Explosion.BlockInteraction interaction,double amps,
        Operation<Explosion> original,HitResult hit,Level castLevel,LivingEntity caster,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver){
        float factor=source==caster&&castLevel==level?
            ArsAffinityPower.apply(glyph,caster,context,1f):1f;
        try(var scope=SpellMagnitudeScope.open(glyph,source,level,factor)){
            return original.call(glyph,level,source,damageSource,calculator,x,y,z,radius,fire,interaction,amps);
        }
    }
    @WrapOperation(method="explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Explosion$BlockInteraction;D)Lnet/minecraft/world/level/Explosion;",
        at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/event/EventHooks;onExplosionStart(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/Explosion;)Z"),
        require=0,remap=false)
    private boolean tyr$bind(Level world,Explosion explosion,Operation<Boolean> original,
        Level level,Entity source,DamageSource damageSource,ExplosionDamageCalculator calculator,
        double x,double y,double z,float radius,boolean fire,Explosion.BlockInteraction interaction,double amps){
        float factor=SpellMagnitudeScope.claim(this,source,level);
        if(world==level&&explosion instanceof SpellMagnitudeScope.Carrier carrier)
            carrier.tyr$bindSpellMagnitude(factor);
        return original.call(world,explosion);
    }
}
