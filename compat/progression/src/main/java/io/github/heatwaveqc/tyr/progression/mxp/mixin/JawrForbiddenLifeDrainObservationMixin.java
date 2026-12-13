package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;

/** One accepted damage pulse, not a fresh cast or XP payout for every channel packet. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.content.ability.LifeDrainAbility",remap=false)
public abstract class JawrForbiddenLifeDrainObservationMixin {
    @WrapOperation(method="channel(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=0,remap=false)
    private boolean tyr$pulse(LivingEntity target,DamageSource damage,float amount,Operation<Boolean> original,Player player){
        boolean accepted=original.call(target,damage,amount);
        if(accepted&&target.level()==player.level())
            DirectMagicActions.forbiddenEffect(player,"life_drain",Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
