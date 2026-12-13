package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.phys.Vec3;

/** Both direct target and cage-captive use paths call this setter exactly once. */
@Pseudo
@Mixin(targets="dev.sterner.witchery.content.ability.TransfixAbility",remap=false)
public abstract class JawrTransfixObservationMixin {
    @WrapOperation(method={
        "use(Lnet/minecraft/world/entity/player/Player;)Z",
        "use(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)Z"
    },at=@At(value="INVOKE",target="Ldev/sterner/witchery/core/api/VillagerTransfix;witchery$setTransfixedLookVector(Lnet/minecraft/world/phys/Vec3;I)V"),require=0,remap=false)
    private void tyr$transfix(@Coerce Object target,Vec3 look,int duration,Operation<Void> original,Player player){
        original.call(target,look,duration);
        DirectMagicActions.transfix(player,target,duration);
    }
}
