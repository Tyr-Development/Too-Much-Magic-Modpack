package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NeoDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/** Only deliberate fire creation, not furnace/Athanor fuel or binding. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.common.item.ItemLavaCrystal",remap=false)
public abstract class NeoLavaCrystalObservationMixin {
    @WrapOperation(method="useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"),require=0,remap=false)
    private boolean tyr$ignite(Level level,BlockPos pos,BlockState state,int flags,Operation<Boolean> original,UseOnContext context){
        boolean result=original.call(level,pos,state,flags);
        if(result&&level==context.getLevel())NeoDirectActions.equipment(context.getPlayer(),level,context.getItemInHand(),"neovitae:lava_crystal",Evidence.NATIVE_EFFECT_ACCEPTED);
        return result;
    }
}
