package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.RootsResourceSkills;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** 1.5.10 source: one positive personal regeneration setter per native pulse. */
@Pseudo
@Mixin(targets="elucent.rootsclassic.event.ComponentSpellsEvent",remap=false)
public abstract class RootsResourceRegenMixin {
    @WrapOperation(method="tickManaRegen(Lnet/minecraft/world/entity/LivingEntity;)V",
        at=@At(value="INVOKE",target="Lelucent/rootsclassic/attachment/ManaAttachment;setMana(F)V"),
        require=0,remap=false)
    private void tyr$regen(@Coerce Object attachment,float target,Operation<Void> original,LivingEntity entity){
        RootsResourceSkills.regen(entity,attachment,target,value->original.call(attachment,value));
    }
}
