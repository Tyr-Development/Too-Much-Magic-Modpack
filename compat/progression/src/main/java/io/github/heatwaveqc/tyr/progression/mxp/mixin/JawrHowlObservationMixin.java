package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Server-only howl body shared by both use overloads. A real howl need not hit a target. */
@Pseudo
@Mixin(targets="dev.sterner.witchery.content.ability.NightHowlAbility",remap=false)
public abstract class JawrHowlObservationMixin {
    @Inject(method="howl(Lnet/minecraft/world/entity/player/Player;)Z",at=@At("RETURN"),require=0,remap=false)
    private void tyr$howled(Player player,CallbackInfoReturnable<Boolean> ci){
        DirectMagicActions.jawrEffect(player,"night_howl",Evidence.NATIVE_EFFECT_RETURN);
    }
}
