package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Scheduled scroll placement, after the native block/entity/catalyst initialization. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.boundary.BoundarySpellScroll$1",remap=false)
public abstract class MahouBoundaryScrollObservationMixin {
    @WrapOperation(method="run()V",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/tile/boundary/BoundaryMahoujinTileEntity;toggle(Lnet/minecraft/world/entity/player/Player;)V"),require=0,remap=false)
    private void tyr$activation(@Coerce Object tile,Player player,Operation<Void> original){
        var start=MahouDirectActions.boundaryStart(tile,player);
        original.call(tile,player);
        MahouDirectActions.boundaryCompleted(player,start);
    }
}
