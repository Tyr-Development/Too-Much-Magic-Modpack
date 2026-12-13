package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.world.damagesource.DamageSource;

/** Actual accepted secondary chain damage only, not the triggering ordinary hit. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.equipment.tool.ThundercallerItem",remap=false)
public abstract class BotaniaThundercallerObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="hurtEnemy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",require=0,remap=false)
    private boolean tyr$chain(ItemStack stack,LivingEntity victim,LivingEntity actor,Operation<Boolean> original){
        if(!(actor instanceof Player p))return original.call(stack,victim,actor);
        Level level=p.level();String id=BotaniaDirectActions.id(p,level,stack);
        return tyr$scope.around(p,()->original.call(stack,victim,actor),
            ()->{if("botania:thunder_sword".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="hurtEnemy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",ordinal=0),require=0,remap=false)
    private boolean tyr$secondary(LivingEntity target,DamageSource source,float amount,Operation<Boolean> original,ItemStack stack,LivingEntity victim,LivingEntity actor){
        boolean accepted=original.call(target,source,amount);
        tyr$scope.accept(actor,accepted&&target!=victim&&source.getEntity()==actor&&actor.level()==target.level());
        return accepted;
    }
}
