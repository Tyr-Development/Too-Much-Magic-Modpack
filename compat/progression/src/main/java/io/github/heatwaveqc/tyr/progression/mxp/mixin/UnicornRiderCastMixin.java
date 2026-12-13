package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Exact 1.0.0 rider-only callsites; never wrap Ability.cast globally or defensive AI. */
@Pseudo
@Mixin(targets="com.unicornacademy.entity.UnicornEntity",remap=false)
public abstract class UnicornRiderCastMixin {
    @WrapOperation(method={
        "tryUseAbility(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;)V",
        "lambda$tryUseAbility$4(Lnet/minecraft/server/level/ServerPlayer;Lcom/unicornacademy/magic/Ability;Lnet/minecraft/server/level/ServerLevel;Lcom/unicornacademy/bond/BondRecord;Lnet/minecraft/world/phys/Vec3;I)V"
    },at=@At(value="INVOKE",target="Lcom/unicornacademy/magic/Ability;cast(Lcom/unicornacademy/magic/CastContext;)Z"),require=0,remap=false)
    private boolean tyr$riderCast(@Coerce Object ability,@Coerce Object context,Operation<Boolean> original){
        Boolean activating=DirectMagicActions.unicornActivating(ability,context);
        boolean accepted=original.call(ability,context);
        DirectMagicActions.unicorn(ability,context,accepted,activating);
        return accepted;
    }
}
