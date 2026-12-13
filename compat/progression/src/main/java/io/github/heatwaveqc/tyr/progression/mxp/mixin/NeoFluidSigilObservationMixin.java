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
import io.github.heatwaveqc.tyr.progression.foundation.NeoSigilPolicy;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Both concrete Water/Lava effects; simulated success alone cannot count. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.api.sigil.effects.PlaceFluidSigilEffect",remap=false)
public abstract class NeoFluidSigilObservationMixin {
    @WrapOperation(method={"useOnAir(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z","useOnBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/phys/Vec3;)Z"},
        at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/api/sigil/effects/PlaceFluidSigilEffect;tryInsertFluid(Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;Lnet/neoforged/neoforge/fluids/FluidStack;Z)Z"),require=0,remap=false)
    private boolean tyr$insert(@Coerce Object effect,IFluidHandler tank,FluidStack fluid,boolean execute,Operation<Boolean> original,Level level,Player actor){
        boolean result=original.call(effect,tank,fluid,execute);
        NeoDirectActions.accepted(actor,level,NeoSigilPolicy.actualFill(execute,result));
        return result;
    }
    @WrapOperation(method={"useOnAir(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z","useOnBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/phys/Vec3;)Z"},
        at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/api/sigil/effects/PlaceFluidSigilEffect;tryPlaceFluid(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/neoforged/neoforge/fluids/FluidStack;)Z"),require=0,remap=false)
    private boolean tyr$place(@Coerce Object effect,Player actor,Level level,BlockPos pos,FluidStack fluid,Operation<Boolean> original){
        boolean result=original.call(effect,actor,level,pos,fluid);
        NeoDirectActions.accepted(actor,level,result);
        return result;
    }
}
