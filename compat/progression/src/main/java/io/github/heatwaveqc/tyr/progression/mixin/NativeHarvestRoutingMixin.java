package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.FluidHarvestEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The native playerDestroy call is reached only after successful legal harvest. */
@Mixin(ServerPlayerGameMode.class)
public abstract class NativeHarvestRoutingMixin {
    @WrapOperation(method="destroyBlock",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/Block;playerDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void tmm$harvest(Block block,Level level,Player player,BlockPos pos,BlockState state,BlockEntity be,ItemStack tool,Operation<Void> original){
        if(player instanceof ServerPlayer p&&level instanceof ServerLevel server){
            FluidHarvestEffects.harvest(p,server,pos,state,()->original.call(block,level,player,pos,state,be,tool));
        }else original.call(block,level,player,pos,state,be,tool);
    }
}
