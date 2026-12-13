package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Only the native verbal timer, not the adjustedCost local used for hunger and overload. */
@Pseudo
@Mixin(targets="com.ssblur.scriptor.events.SpellChat",remap=false)
public abstract class ScriptorChatTimingMixin {
    @WrapOperation(method="castFromChat",at=@At(value="INVOKE",
        target="Lcom/ssblur/scriptor/extension/EntityCastCooldownExtension;setCastCooldown(Lnet/minecraft/world/entity/Entity;J)V"),
        require=0,remap=false)
    private void tyr$verbalCooldown(@Coerce Object extension,Entity caster,long cost,Operation<Void> original){
        NativeSpellTiming.scriptorScope(caster,()->{original.call(extension,caster,cost);return null;});
    }
}
