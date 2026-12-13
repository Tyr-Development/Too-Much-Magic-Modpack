package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.InteractionResultHolder;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The exact consuming native result follows the paid activation. Ore rendering is client-only. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.PlentifulMantleRodItem",remap=false)
public abstract class BotaniaDiviningRodObservationMixin {
    @Inject(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At("RETURN"),require=0,remap=false)
    private void tyr$divine(Level level,Player player,InteractionHand hand,CallbackInfoReturnable<InteractionResultHolder<ItemStack>> ci){
        var result=ci.getReturnValue();
        String id=BotaniaDirectActions.id(player,level,result.getObject());
        if("botania:divining_rod".equals(id)&&result.getResult().consumesAction())
            BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_RETURN);
    }
}
