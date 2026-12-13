package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.PrimalDirectCast;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** 6.0.7 exact scroll.use cast after native server and cooldown gates, before consumption. */
@Pseudo
@Mixin(targets="com.verdantartifice.primalmagick.common.items.wands.SpellScrollItem",remap=false)
public abstract class PrimalScrollObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
        at=@At(value="INVOKE",target="Lcom/verdantartifice/primalmagick/common/spells/SpellPackage;cast(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"),require=0,remap=false)
    private void tyr$scroll(@Coerce Object spellPackage,Level level,LivingEntity caster,ItemStack scroll,Operation<Void> original){
        PrimalDirectCast.scroll(spellPackage,level,caster,()->original.call(spellPackage,level,caster,scroll));
    }
}
