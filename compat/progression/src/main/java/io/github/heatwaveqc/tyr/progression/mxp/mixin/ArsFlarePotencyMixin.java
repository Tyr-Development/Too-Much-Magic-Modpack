package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ArsAffinityPower;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Exact pinned glyph base magnitude, before IDamageEffect adds flat native stats.
 * The inverted Heal damage path uses this seam, normal healing uses its own exclusive call. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.spell.effect.EffectFlare",remap=false)
public abstract class ArsFlarePotencyMixin {
    @WrapOperation(method="damage(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;F)V",
        at=@At(value="INVOKE",target="Lcom/hollingsworth/arsnouveau/common/spell/effect/EffectFlare;attemptDamage(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
        require=0,remap=false)
    private boolean tyr$baseDamage(@Coerce Object glyph,Level level,LivingEntity caster,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver,Entity target,
        DamageSource source,float amount,Operation<Boolean> original){
        return original.call(glyph,level,caster,stats,context,resolver,target,source,
            ArsAffinityPower.apply(glyph,caster,context,amount));
    }

    /** Native Cinder baseDamage write precedes the spawn; the carrier's later
     * speed and block-state bonus are native and independent. */
    @WrapOperation(method="spawnCinders(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="FIELD",target="Lcom/hollingsworth/arsnouveau/common/entity/Cinder;baseDamage:F",
            opcode=org.objectweb.asm.Opcodes.PUTFIELD),require=0,remap=false)
    private void tyr$cinderBase(@Coerce Object carrier,float amount,Operation<Void> original,
        LivingEntity caster,Level world,net.minecraft.world.phys.Vec3 point,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver){
        original.call(carrier,ArsAffinityPower.apply(this,caster,context,amount));
    }
}
