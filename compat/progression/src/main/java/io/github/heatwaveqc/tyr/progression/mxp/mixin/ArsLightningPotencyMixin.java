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

/** Pinned 5.13.5: the three Double.floatValue calls read ampScalar, wetBonus,
 * and base DAMAGE before the independent flat stats addition. Snapshot each
 * intrinsic component during the same native cast, never on carrier ticks. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.spell.effect.EffectLightning",remap=false)
public abstract class ArsLightningPotencyMixin {
    @WrapOperation(method="onResolve(Lnet/minecraft/world/phys/HitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="INVOKE",target="Ljava/lang/Double;floatValue()F"),require=0,remap=false)
    private float tyr$lightningComponent(Double value,Operation<Float> original,
        HitResult hit,Level level,LivingEntity caster,@Coerce Object stats,
        @Coerce Object context,@Coerce Object resolver){
        return ArsAffinityPower.apply(this,caster,context,original.call(value));
    }
}
