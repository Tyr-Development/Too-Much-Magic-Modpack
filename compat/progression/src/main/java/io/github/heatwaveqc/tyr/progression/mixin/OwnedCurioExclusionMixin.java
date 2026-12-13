package io.github.heatwaveqc.tyr.progression.mixin;

import io.github.heatwaveqc.tyr.progression.runtime.EquipmentExclusion;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional pinned Curios native slot validation boundary. No hard dependency. */
@Pseudo
@Mixin(targets="top.theillusivec4.curios.mixin.CuriosImplMixinHooks",remap=false)
public abstract class OwnedCurioExclusionMixin {
    @Inject(method="isStackValid",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void tyr$denyOwnedExclusion(@Coerce Object context,ItemStack stack,CallbackInfoReturnable<Boolean> cir){
        if(MxpReflect.call(context,"entity") instanceof ServerPlayer p&&EquipmentExclusion.blocked(p,stack))
            cir.setReturnValue(false);
    }
}
