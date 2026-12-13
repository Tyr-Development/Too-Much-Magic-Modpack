package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Kotlin object member extension; only the scoped successful player-cast callers can alter it. */
@Pseudo
@Mixin(targets="com.ssblur.scriptor.extension.EntityCastCooldownExtension",remap=false)
public abstract class ScriptorCastTimingMixin {
    @WrapMethod(method="setCastCooldown(Lnet/minecraft/world/entity/Entity;J)V",require=0,remap=false)
    private void tyr$cooldown(Entity entity,long cost,Operation<Void> original){
        original.call(entity,NativeSpellTiming.scriptorCost(entity,cost));
    }
}
