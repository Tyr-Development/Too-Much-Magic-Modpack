package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** 2.0.14 castFromItem invokes the callback first on fizzle and second after the cast. */
@Pseudo
@Mixin(targets="com.ssblur.scriptor.helpers.SpellbookHelper",remap=false)
public abstract class ScriptorBookTimingMixin {
    @WrapOperation(method="castFromItem",at=@At(value="INVOKE",
        target="Lkotlin/jvm/functions/Function2;invoke(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",ordinal=1),
        require=0,remap=false)
    private Object tyr$paidBookCooldown(@Coerce Object callback,Object player,Object time,Operation<Object> original){
        return NativeSpellTiming.scriptorScope(player,()->original.call(callback,player,time));
    }
}
