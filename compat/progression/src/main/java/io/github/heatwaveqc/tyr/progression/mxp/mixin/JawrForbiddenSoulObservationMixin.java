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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** Observe explicit soul-form entry and accepted possession, not return to shell or passive ticks. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.content.ability.SoulFormAbility$Companion",remap=false)
public abstract class JawrForbiddenSoulObservationMixin {
    @WrapOperation(method="useSoulForm(Lnet/minecraft/world/entity/player/Player;)Z",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/possession/SoulFormHandler;activateSoulForm(Lnet/minecraft/server/level/ServerPlayer;)V"),require=0,remap=false)
    private void tyr$entry(@Coerce Object handler,ServerPlayer player,Operation<Void> original){
        original.call(handler,player);
        if(DirectMagicActions.soulActive(player))
            DirectMagicActions.forbiddenEffect(player,"soul_form",Evidence.NATIVE_EFFECT_ACCEPTED);
    }
    @WrapOperation(method="useSoulForm(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Ldev/sterner/witchery/core/api/IAbility;)Z",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/possession/SoulFormHandler;attemptPossession(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/Mob;)Z"),require=0,remap=false)
    private boolean tyr$possess(@Coerce Object handler,ServerPlayer player,Mob mob,Operation<Boolean> original){
        boolean accepted=original.call(handler,player,mob);
        if(accepted)DirectMagicActions.forbiddenEffect(player,"soul_form",Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
