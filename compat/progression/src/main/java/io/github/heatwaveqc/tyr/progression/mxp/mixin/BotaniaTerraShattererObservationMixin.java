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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaTerraMiningScope;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

@Pseudo
@Mixin(targets="velrondevs.botania.common.item.equipment.tool.terrasteel.TerraShattererItem",remap=false)
public abstract class BotaniaTerraShattererObservationMixin {
    @WrapMethod(method="breakOtherBlock(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V",require=0,remap=false)
    private void tyr$area(Player player,ItemStack stack,BlockPos start,BlockPos pos,Direction face,Operation<Void> original){
        BotaniaTerraMiningScope.around(player,stack,()->original.call(player,stack,start,pos,face));
    }
}
