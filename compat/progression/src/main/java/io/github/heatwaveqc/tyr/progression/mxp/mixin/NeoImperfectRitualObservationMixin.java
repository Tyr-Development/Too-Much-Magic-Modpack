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
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pinned imperfect stone terminal result, called by the native manual bare-hand block action. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.common.blockentity.ImperfectRitualStoneBlockEntity",remap=false)
public abstract class NeoImperfectRitualObservationMixin {
    @Inject(method="performRitual(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/breakinblocks/neovitae/ritual/ImperfectRitual;Lcom/breakinblocks/neovitae/common/datamap/ImperfectRitualStats;Lnet/minecraft/world/entity/player/Player;)Lcom/breakinblocks/neovitae/ritual/RitualResult;",
        at=@At("RETURN"),require=0,remap=false)
    private void tyr$completed(Level level,BlockPos pos,@Coerce Object ritual,@Coerce Object stats,Player player,CallbackInfoReturnable<Object> ci){
        NeoDirectActions.imperfect(player,level,ritual,ci.getReturnValue());
    }
}
