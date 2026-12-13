package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.SpellMagnitudeScope;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Only the actual entity-damage argument after native exposure/cap math.
 * No change to native block list, blast radius, knockback or fire. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.api.util.ANExplosion",remap=false)
public abstract class ArsExplosionCarrierPotencyMixin implements SpellMagnitudeScope.Carrier {
    @Unique private float tyr$spellMagnitudeFactor=1f;
    @Unique private boolean tyr$spellMagnitudeBound;
    @Override public void tyr$bindSpellMagnitude(float factor){
        if(tyr$spellMagnitudeBound)return;
        tyr$spellMagnitudeBound=true;
        if(SpellMagnitudeScope.valid(factor))tyr$spellMagnitudeFactor=factor;
    }
    @WrapOperation(method="explode()V",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
        require=0,remap=false)
    private boolean tyr$entityDamage(Entity entity,DamageSource source,float amount,Operation<Boolean> original){
        return original.call(entity,source,SpellMagnitudeScope.scale(amount,tyr$spellMagnitudeFactor));
    }
}
