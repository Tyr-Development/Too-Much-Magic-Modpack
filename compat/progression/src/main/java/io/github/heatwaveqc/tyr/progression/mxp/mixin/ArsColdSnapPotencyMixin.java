package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ArsAffinityPower;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Exact pinned glyph base magnitude, before IDamageEffect adds flat native stats.
 * The inverted Heal damage path uses this seam, normal healing uses its own exclusive call. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.spell.effect.EffectColdSnap",remap=false)
public abstract class ArsColdSnapPotencyMixin {
    @WrapOperation(method="damage(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;IF)V",
        at=@At(value="INVOKE",target="Lcom/hollingsworth/arsnouveau/common/spell/effect/EffectColdSnap;attemptDamage(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
        require=0,remap=false)
    private boolean tyr$baseDamage(@Coerce Object glyph,Level level,LivingEntity caster,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver,Entity target,
        DamageSource source,float amount,Operation<Boolean> original){
        return original.call(glyph,level,caster,stats,context,resolver,target,source,
            ArsAffinityPower.apply(glyph,caster,context,amount));
    }
}
