package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.SpellMagnitudeScope;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.SpellCarrierMagnitude;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Native Ars 5.13.5 falling carrier. Only carriers with a verified stored
 * cast factor change. The two independent native damage routes preserve
 * distance/velocity calculation, block-state bonus, and victim selection. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.entity.EnchantedFallingBlock",remap=false)
public abstract class ArsFallingCarrierPotencyMixin {
    // Native floor and cap define the unmodified distance damage.
    @ModifyVariable(method="causeFallDamage(FFLnet/minecraft/world/damagesource/DamageSource;)Z",
        at=@At("STORE"),index=7,require=0,remap=false)
    private float tyr$fallMagnitude(float amount){
        return SpellMagnitudeScope.scale(amount,SpellCarrierMagnitude.factor((Entity)(Object)this));
    }

    // Native collision damage applies speed and block-state bonuses separately.
    // Cinders have their base already scaled and are not marked, so cannot
    // receive this factor a second time.
    @WrapOperation(method="onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V",
        at=@At(value="FIELD",target="Lcom/hollingsworth/arsnouveau/common/entity/EnchantedFallingBlock;baseDamage:F",
            opcode=Opcodes.GETFIELD),require=0,remap=false)
    private float tyr$collisionBase(@Coerce Object carrier,Operation<Float> original){
        float nativeBase=original.call(carrier);
        return carrier instanceof Entity entity?
            SpellMagnitudeScope.scale(nativeBase,SpellCarrierMagnitude.factor(entity)):nativeBase;
    }
}
