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

/** Exact Ars Elemental 0.7.11.3 direct magnitude, before native flat damage.
 * The native effect owns all gates, secondary statuses and target selection. */
@Pseudo
@Mixin(targets="alexthw.ars_elemental.common.glyphs.EffectSpores",remap=false)
public abstract class ArsElementalSporesPotencyMixin {
    @WrapOperation(method="damage(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;FILnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="INVOKE",target="Lalexthw/ars_elemental/common/glyphs/EffectSpores;attemptDamage(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=0,remap=false)
    private boolean tyr$baseDamage(@Coerce Object glyph,Level level,LivingEntity caster,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver,Entity target,
        DamageSource source,float amount,Operation<Boolean> original){
        return original.call(glyph,level,caster,stats,context,resolver,target,source,
            ArsAffinityPower.applyElemental(glyph,caster,context,amount));
    }
}
