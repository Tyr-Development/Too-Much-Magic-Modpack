package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ForbiddenSummonScope;

@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.content.ability.SummonUndeadAbility",remap=false)
public abstract class JawrForbiddenSummonObservationMixin {
    @WrapMethod(method="use(Lnet/minecraft/world/entity/player/Player;)Z",require=0,remap=false)
    private boolean tyr$cast(Player player,Operation<Boolean> original){
        return ForbiddenSummonScope.cast(player,()->original.call(player));
    }
}
