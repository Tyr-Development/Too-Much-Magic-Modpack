package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.SpellMagnitudeScope;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ArsAffinityPower;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.SpellCarrierMagnitude;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Exact Ars 5.13.5 spawn sites. Preserve the actual inventory/generated
 * rocket payload, split count, flight and target attachment. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.spell.effect.EffectFirework",remap=false)
public abstract class ArsFireworkPotencyMixin {
    @WrapOperation(method="onResolveEntity(Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/hollingsworth/arsnouveau/api/spell/SpellStats;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;Lcom/hollingsworth/arsnouveau/api/spell/SpellResolver;)V",
        at=@At(value="INVOKE",target="Lcom/hollingsworth/arsnouveau/common/spell/effect/EffectFirework;spawnFireworkOnEntity(Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"),
        require=0,remap=false)
    private void tyr$entityScope(@Coerce Object glyph,EntityHitResult hit,Level world,
        LivingEntity owner,ItemStack stack,Operation<Void> original,EntityHitResult castHit,
        Level castWorld,LivingEntity caster,@Coerce Object stats,@Coerce Object context,@Coerce Object resolver){
        float factor=owner==caster&&world==castWorld&&hit==castHit?
            ArsAffinityPower.apply(glyph,caster,context,1f):1f;
        try(var scope=SpellMagnitudeScope.open(glyph,owner,world,factor)){
            original.call(glyph,hit,world,owner,stack);
        }
    }
    @WrapOperation(method="spawnFireworkOnEntity(Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
        require=0,remap=false)
    private boolean tyr$entityRocket(Level world,Entity entity,Operation<Boolean> original,
        EntityHitResult hit,Level castWorld,LivingEntity owner,ItemStack stack){
        float factor=SpellMagnitudeScope.claim(this,owner,castWorld);
        if(world==castWorld&&entity instanceof FireworkRocketEntity rocket&&
            rocket.level()==world&&rocket.getOwner()==owner)
            SpellCarrierMagnitude.bind(rocket,factor);
        return original.call(world,entity);
    }
    @WrapOperation(method="spawnFireworkOnBlock(Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;ILnet/minecraft/world/item/ItemStack;Lcom/hollingsworth/arsnouveau/api/spell/SpellContext;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
        require=0,remap=false)
    private boolean tyr$blockRocket(Level world,Entity entity,Operation<Boolean> original,
        BlockHitResult hit,Level castWorld,LivingEntity owner,int index,ItemStack stack,@Coerce Object context){
        if(world==castWorld&&entity instanceof FireworkRocketEntity rocket&&
            rocket.level()==world&&rocket.getOwner()==owner)
            SpellCarrierMagnitude.bind(rocket,ArsAffinityPower.apply(this,owner,context,1f));
        return original.call(world,entity);
    }
}
