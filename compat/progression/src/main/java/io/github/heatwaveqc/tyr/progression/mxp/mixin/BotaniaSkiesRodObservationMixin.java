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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;

/** One transition into active flight, never inventoryTick or Avatar boost. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.SkiesRodItem",remap=false)
public abstract class BotaniaSkiesRodObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/rod/SkiesRodItem;setFlying(Lnet/minecraft/world/item/ItemStack;Z)V"),require=0,remap=false)
    private void tyr$flight(@Coerce Object rod,ItemStack stack,boolean flying,Operation<Void> original,Level level,Player player,InteractionHand hand){
        String id=BotaniaDirectActions.id(player,level,stack);
        Object before=id==null?null:MxpReflect.staticCall("velrondevs.botania.common.item.rod.SkiesRodItem","isFlying",stack);
        original.call(rod,stack,flying);
        Object after=id==null?null:MxpReflect.staticCall("velrondevs.botania.common.item.rod.SkiesRodItem","isFlying",stack);
        if("botania:tornado_rod".equals(id)&&flying&&before instanceof Boolean b&&after instanceof Boolean a&&BotaniaDirectPolicy.activation(b,a))
            BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
    }
}
