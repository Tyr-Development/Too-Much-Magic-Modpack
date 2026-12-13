package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.ScopedArmorPierce;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Apothic Attributes 2.11.0 reads shred first and pierce second in this exact method. */
@Pseudo
@Mixin(targets="dev.shadowsoffire.apothic_attributes.api.ALCombatRules",remap=false)
public abstract class ApothicScopedArmorPierceMixin {
    @WrapOperation(method="getDamageAfterArmor",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D",ordinal=1,remap=false),require=0,remap=false)
    private static double tmm$pierce(LivingEntity actor,Holder<Attribute> attribute,Operation<Double> original,
        LivingEntity target,DamageSource source,float amount,float armor,float toughness){
        return ScopedArmorPierce.value(actor,attribute,target,source,original.call(actor,attribute));
    }
}
