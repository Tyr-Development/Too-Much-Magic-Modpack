package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ArsAffinityPower;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Pinned 5.13.5: all three native formation loops pass the same computed
 * damage to spawnFangs. Scale only the carrier's stored damage, not count,
 * warmup, duration, positions, terrain or native ally filtering. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.spell.effect.EffectFangs",remap=false)
public abstract class ArsFangsPotencyMixin {
    @WrapOperation(method="onResolve(Lnet/minecraft/world/phys/HitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="INVOKE",target="Lcom/hollingsworth/arsnouveau/common/spell/effect/EffectFangs;spawnFangs(Lnet/minecraft/world/level/Level;DDDDFILnet/minecraft/world/entity/LivingEntity;F)V"),
        require=0,remap=false)
    private void tyr$fangDamage(@Coerce Object glyph,Level level,double x,double z,
        double minY,double maxY,float angle,int warmup,LivingEntity owner,float damage,
        Operation<Void> original,HitResult hit,Level castLevel,LivingEntity caster,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver){
        float adjusted=owner==caster&&level==castLevel?
            ArsAffinityPower.apply(glyph,owner,context,damage):damage;
        original.call(glyph,level,x,z,minY,maxY,angle,warmup,owner,adjusted);
    }
}
