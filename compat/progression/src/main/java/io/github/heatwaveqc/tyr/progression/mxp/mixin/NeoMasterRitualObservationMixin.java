package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NeoDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Exact crystal interaction, not general activation or ongoing ritual work. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.common.block.BlockMasterRitualStone",remap=false)
public abstract class NeoMasterRitualObservationMixin {
    @WrapOperation(method="useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;",
        at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/common/blockentity/MasterRitualStoneBlockEntity;activateRitual(Lcom/breakinblocks/neovitae/ritual/Ritual;Lnet/minecraft/world/entity/player/Player;I)Z"),require=0,remap=false)
    private boolean tyr$activate(@Coerce Object tile,@Coerce Object ritual,Player actor,int crystal,Operation<Boolean> original){
        Level level=tile instanceof BlockEntity be?be.getLevel():null;
        String id=NeoDirectActions.ritualId(ritual,actor,level);
        boolean result=original.call(tile,ritual,actor,crystal);
        NeoDirectActions.master(tile,actor,level,id,result);
        return result;
    }
}
