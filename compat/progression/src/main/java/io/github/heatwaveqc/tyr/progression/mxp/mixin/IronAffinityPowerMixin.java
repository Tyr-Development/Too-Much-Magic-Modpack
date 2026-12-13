package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import io.github.heatwaveqc.tyr.progression.mxp.hooks.IronAffinityPower;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Independent native calculations in pinned AbstractSpell: neither calls the other.
 * Apply at the magnitude boundary, not on resulting damage or healing events. */
@Pseudo
@Mixin(targets="io.redspace.ironsspellbooks.api.spells.AbstractSpell",remap=false)
public abstract class IronAffinityPowerMixin {
    @Inject(method="getSpellPower(ILnet/minecraft/world/entity/Entity;)F",at=@At("RETURN"),cancellable=true,require=0,remap=false)
    private void tyr$spellPower(int level,Entity actor,CallbackInfoReturnable<Float> cir){
        cir.setReturnValue(IronAffinityPower.apply(this,actor,cir.getReturnValueF()));
    }
    @Inject(method="getEntityPowerMultiplier(Lnet/minecraft/world/entity/LivingEntity;)F",at=@At("RETURN"),cancellable=true,require=0,remap=false)
    private void tyr$powerMultiplier(LivingEntity actor,CallbackInfoReturnable<Float> cir){
        cir.setReturnValue(IronAffinityPower.apply(this,actor,cir.getReturnValueF()));
    }
}
