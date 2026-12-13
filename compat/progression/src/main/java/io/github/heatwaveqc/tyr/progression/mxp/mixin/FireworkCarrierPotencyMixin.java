package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.SpellMagnitudeScope;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.SpellCarrierMagnitude;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** MC 1.21.1 attached-target and exposed-neighbor damage calls.
 * Unmarked ordinary rockets and other damage sources remain entirely native. */
@Mixin(FireworkRocketEntity.class)
public abstract class FireworkCarrierPotencyMixin {
    @WrapOperation(method="dealExplosionDamage()V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
        require=0)
    private boolean tyr$rocketDamage(LivingEntity target,DamageSource source,float amount,Operation<Boolean> original){
        FireworkRocketEntity rocket=(FireworkRocketEntity)(Object)this;
        float adjusted=source.getDirectEntity()==rocket?
            SpellMagnitudeScope.scale(amount,SpellCarrierMagnitude.factor(rocket)):amount;
        return original.call(target,source,adjusted);
    }
}
