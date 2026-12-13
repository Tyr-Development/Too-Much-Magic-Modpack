package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;

/** Both Lands and Depths use this native placement helper; only actual manual placement. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.LandsRodItem",remap=false)
public abstract class BotaniaLandsRodObservationMixin {
    @WrapOperation(method="place(Lnet/minecraft/world/item/context/UseOnContext;Lnet/minecraft/world/level/block/Block;IFFF)Lnet/minecraft/world/InteractionResult;",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/helper/PlayerHelper;substituteUse(Lnet/minecraft/world/item/context/UseOnContext;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/InteractionResult;"),require=0,remap=false)
    private static InteractionResult tyr$place(UseOnContext context,ItemStack substitute,Operation<InteractionResult> original){
        var player=context.getPlayer();var level=context.getLevel();
        String id=BotaniaDirectActions.id(player,level,context.getItemInHand());
        var result=original.call(context,substitute);
        if(result.consumesAction()&&("botania:dirt_rod".equals(id)||"botania:cobble_rod".equals(id)||"botania:vibrant_plains_rod".equals(id)))
            BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_RETURN);
        return result;
    }
}
