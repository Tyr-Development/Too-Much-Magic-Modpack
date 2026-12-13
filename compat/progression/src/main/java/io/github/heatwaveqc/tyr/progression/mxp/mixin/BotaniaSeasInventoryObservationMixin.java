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
import java.util.function.Consumer;
import net.minecraft.world.inventory.ClickAction;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** True follows actual filled-item delivery, not the preliminary mana simulation. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.SeasRodItem",remap=false)
public abstract class BotaniaSeasInventoryObservationMixin {
    @Inject(method="fillItemWithWater(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/inventory/ClickAction;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;)Z",
        at=@At("RETURN"),require=0,remap=false)
    private static void tyr$fill(ItemStack rod,ClickAction click,Player player,ItemStack target,Consumer<ItemStack> delivery,CallbackInfoReturnable<Boolean> ci){
        String id=BotaniaDirectActions.id(player,player.level(),rod);
        if(ci.getReturnValue()&&"botania:water_rod".equals(id))
            BotaniaDirectActions.completed(player,player.level(),id,Evidence.NATIVE_EFFECT_RETURN);
    }
}
