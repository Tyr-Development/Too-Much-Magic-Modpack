package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import io.github.heatwaveqc.tyr.progression.mxp.hooks.ArsAffinityPower;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Elemental 0.7.11.3: snapshot base magnitude in the cast-local float
 * before constructing the delayed jet marker, not on each later hit. */
@Pseudo
@Mixin(targets="alexthw.ars_elemental.common.glyphs.EffectWaterJet",remap=false)
public abstract class ArsElementalWaterJetPotencyMixin {
    @ModifyVariable(method="onResolve(Lnet/minecraft/world/phys/HitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At("STORE"),index=7,require=0,remap=false)
    private float tyr$jetBase(float amount,HitResult hit,Level level,LivingEntity caster,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver){
        return ArsAffinityPower.applyElemental(this,caster,context,amount);
    }
}
