package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Player-operated boundary switch only: do not instrument the shared toggle used by native ticks. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.tile.boundary.BoundaryMahoujinTileEntity",remap=false)
public abstract class MahouBoundaryManualObservationMixin {
    @WrapOperation(method="pickupOrToggle(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/tile/boundary/BoundaryMahoujinTileEntity;toggle(Lnet/minecraft/world/entity/player/Player;)V"),require=0,remap=false)
    private void tyr$activation(@Coerce Object tile,Player player,Operation<Void> original){
        var start=MahouDirectActions.boundaryStart(tile,player);
        original.call(tile,player);
        MahouDirectActions.boundaryCompleted(player,start);
    }
}
