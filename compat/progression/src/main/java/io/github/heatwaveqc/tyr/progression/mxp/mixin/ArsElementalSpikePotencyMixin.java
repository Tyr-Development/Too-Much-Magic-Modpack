package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ArsAffinityPower;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.SpellCarrierMagnitude;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Elemental 0.7.11.3. Both upright variants consume the same native base
 * local. Falling spikes instead store a factor on the exact native carrier. */
@Pseudo
@Mixin(targets="alexthw.ars_elemental.common.glyphs.EffectSpike",remap=false)
public abstract class ArsElementalSpikePotencyMixin {
    @ModifyVariable(method="summonSpike(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec3;)V",
        at=@At("STORE"),index=8,require=0,remap=false)
    private float tyr$upright(float amount,Level level,LivingEntity caster,
        @Coerce Object stats,@Coerce Object context,@Coerce Object resolver,
        BlockPos pos,Vec3 target){
        return ArsAffinityPower.applyElemental(this,caster,context,amount);
    }

    @WrapOperation(method="onResolveEntity(Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="INVOKE",target="Lalexthw/ars_elemental/common/entity/spikes/EnchantedDripstoneEntity;setHurtsEntities(FI)V"),
        require=0,remap=false)
    private void tyr$fallEntity(@Coerce Object spike,float amount,int cap,Operation<Void> original,
        EntityHitResult hit,Level level,LivingEntity caster,@Coerce Object stats,
        @Coerce Object context,@Coerce Object resolver){
        original.call(spike,amount,cap);
        if(spike instanceof Entity carrier&&carrier.level()==level)
            SpellCarrierMagnitude.bind(carrier,ArsAffinityPower.applyElemental(this,caster,context,1f));
    }

    @WrapOperation(method="onResolveBlock(Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="INVOKE",target="Lalexthw/ars_elemental/common/entity/spikes/EnchantedDripstoneEntity;setHurtsEntities(FI)V"),
        require=0,remap=false)
    private void tyr$fallBlock(@Coerce Object spike,float amount,int cap,Operation<Void> original,
        BlockHitResult hit,Level level,LivingEntity caster,@Coerce Object stats,
        @Coerce Object context,@Coerce Object resolver){
        original.call(spike,amount,cap);
        if(spike instanceof Entity carrier&&carrier.level()==level)
            SpellCarrierMagnitude.bind(carrier,ArsAffinityPower.applyElemental(this,caster,context,1f));
    }
}
