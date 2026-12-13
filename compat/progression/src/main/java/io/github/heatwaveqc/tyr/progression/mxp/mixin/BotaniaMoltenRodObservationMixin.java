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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Only completed native smelting transformation, not the repeated charge cost. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.MoltenCoreRodItem",remap=false)
public abstract class BotaniaMoltenRodObservationMixin {
    @WrapOperation(method="lambda$onUseTick$2(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/item/ItemStack;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),require=0,remap=false)
    private static boolean tyr$smelt(Level level,BlockPos pos,BlockState state,Operation<Boolean> original,Player player,BlockHitResult hit,Level castLevel,ItemStack rod){
        boolean accepted=original.call(level,pos,state);
        String id=BotaniaDirectActions.id(player,level,rod);
        if(accepted&&level==castLevel&&"botania:smelt_rod".equals(id))
            BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
