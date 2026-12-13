package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;

/** Only the real native teleport, after the death-location and same-dimension gates. */
@Pseudo
@Mixin(targets="dev.sterner.witchery.content.ability.DeathTeleportAbility",remap=false)
public abstract class JawrDeathTeleportObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/entity/player/Player;)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayer;teleportTo(DDD)V"),require=0,remap=false)
    private void tyr$teleport(ServerPlayer player,double x,double y,double z,Operation<Void> original){
        original.call(player,x,y,z);
        if(player.position().distanceToSqr(x,y,z)<1.0e-6)
            DirectMagicActions.jawrEffect(player,"death_teleport",Evidence.NATIVE_EFFECT_ACCEPTED);
    }
}
