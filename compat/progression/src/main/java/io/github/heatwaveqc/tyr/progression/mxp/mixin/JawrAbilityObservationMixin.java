package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;

/** Only six audited activation IDs use the native boolean as activation evidence. */
@Pseudo
@Mixin(targets="dev.sterner.witchery.feature.ability.AbilityExecutor",remap=false)
public abstract class JawrAbilityObservationMixin {
    @WrapOperation(method="execute(Lnet/minecraft/world/entity/player/Player;Ldev/sterner/witchery/core/api/IAbility;)Z",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery/core/api/IAbility;use(Lnet/minecraft/world/entity/player/Player;)Z"),require=0,remap=false)
    private boolean tyr$activate(@Coerce Object ability,Player player,Operation<Boolean> original){
        boolean result=original.call(ability,player);
        DirectMagicActions.jawrActivation(player,ability,result);
        return result;
    }
}
