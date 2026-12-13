package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.GoetyAffinityPower;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Separate from native soul settlement: free and channeled native effects
 * need magnitude too. Wrap the same chainable native effect invocation, not
 * the payment, preview, start-cast, servant or generic damage event. */
@Pseudo
@Mixin(targets="com.Polarice3.Goety.common.items.magic.DarkWand",remap=false)
public abstract class GoetyPersonalSpellScopeMixin {
    @WrapOperation(method="MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V",
        at=@At(value="INVOKE",target="Lcom/Vivideru/Goety/common/magic/SpellTypeDamage;cast(Lcom/Polarice3/Goety/api/magic/ISpell;Ljava/lang/Runnable;)V"),
        require=0,remap=false)
    private void tyr$personalResult(@Coerce Object spell,Runnable effect,Operation<Void> original,
        ItemStack stack,Level world,LivingEntity caster,@Coerce Object actualSpell){
        // An unexpected mismatch must also shadow any outer result frame.
        Object verified=spell==actualSpell?spell:null;
        original.call(spell,(Runnable)()->GoetyAffinityPower.run(verified,caster,world,stack,effect));
    }
}
