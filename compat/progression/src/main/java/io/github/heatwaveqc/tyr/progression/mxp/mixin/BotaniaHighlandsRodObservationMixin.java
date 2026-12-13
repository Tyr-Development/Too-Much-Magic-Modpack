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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;

/** Native outer use returns success even with no placement. Observe the substitute block action. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.HighlandsRodItem",remap=false)
public abstract class BotaniaHighlandsRodObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/helper/PlayerHelper;substituteUse(Lnet/minecraft/world/item/context/UseOnContext;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/InteractionResult;"),require=0,remap=false)
    private InteractionResult tyr$place(UseOnContext context,ItemStack substitute,Operation<InteractionResult> original,Level level,Player player,InteractionHand hand){
        String id=BotaniaDirectActions.id(player,level,player.getItemInHand(hand));
        var result=original.call(context,substitute);
        if(result.consumesAction()&&"botania:skydirt_rod".equals(id)&&context.getPlayer()==player&&context.getLevel()==level)
            BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_RETURN);
        return result;
    }
}
