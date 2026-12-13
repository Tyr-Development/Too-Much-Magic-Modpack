package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;

/** Air placement only; clicked-block route delegates to Lands. Color selection is not a cast. */
@Pseudo
@Mixin(targets="velrondevs.botania.module.botaniaextras.item.VibrantPlainsRodItem",remap=false)
public abstract class BotaniaVibrantPlainsObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/helper/PlayerHelper;substituteUse(Lnet/minecraft/world/item/context/UseOnContext;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/InteractionResult;"),require=0,remap=false)
    private InteractionResult tyr$place(UseOnContext context,ItemStack replacement,Operation<InteractionResult> original,Level level,Player player,InteractionHand hand){
        String id=BotaniaDirectActions.id(player,level,player.getItemInHand(hand));
        var result=original.call(context,replacement);
        if(result.consumesAction()&&context.getPlayer()==player&&context.getLevel()==level&&"botania:vibrant_plains_rod".equals(id))
            BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_RETURN);
        return result;
    }
}
