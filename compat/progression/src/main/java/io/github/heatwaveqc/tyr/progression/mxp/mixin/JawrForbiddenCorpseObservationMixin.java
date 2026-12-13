package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In this specific pinned ability false is the terminal branch after the nonempty corpse loop. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.content.ability.CorpseExplosionAbility",remap=false)
public abstract class JawrForbiddenCorpseObservationMixin {
    @Inject(method="use(Lnet/minecraft/world/entity/player/Player;)Z",at=@At("RETURN"),require=0,remap=false)
    private void tyr$detonated(Player player,CallbackInfoReturnable<Boolean> ci){
        if(Boolean.FALSE.equals(ci.getReturnValue()))
            DirectMagicActions.forbiddenEffect(player,"corpse_explosion",Evidence.NATIVE_EFFECT_RETURN);
    }
}
