package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.GoetySchoolStats;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Goety 3.2.3 typed getters select one native attribute; augment only the selected school's Tyr contribution. */
@Pseudo
@Mixin(targets="com.Polarice3.Goety.init.ModAttributes",remap=false)
public abstract class GoetySchoolStatsMixin {
    private static final String READ="Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D";
    @WrapOperation(method="getPotency(Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)I",
        at=@At(value="INVOKE",target=READ),require=0,remap=false)
    private static double tyr$potency(LivingEntity actor,Holder<Attribute> selected,Operation<Double> original){
        return GoetySchoolStats.selected(actor,selected,original.call(actor,selected),false);
    }
    @WrapOperation(method="getSoulDiscount(Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)D",
        at=@At(value="INVOKE",target=READ),require=0,remap=false)
    private static double tyr$discount(LivingEntity actor,Holder<Attribute> selected,Operation<Double> original){
        return GoetySchoolStats.selected(actor,selected,original.call(actor,selected),true);
    }
}
