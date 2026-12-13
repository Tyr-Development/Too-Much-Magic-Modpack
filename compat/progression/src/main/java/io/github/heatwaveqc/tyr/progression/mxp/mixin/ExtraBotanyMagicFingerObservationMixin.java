package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Accepted magical heal reversal only, not mana-pool transfer or ordinary hit. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.equipment.tool.MagicFingerItem",remap=false)
public abstract class ExtraBotanyMagicFingerObservationMixin {
    @WrapOperation(method="hurtEnemy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$reverse(LivingEntity target,MobEffectInstance effect,Entity nativeSource,Operation<Boolean> original,ItemStack stack,LivingEntity victim,LivingEntity attacker){
        boolean accepted=original.call(target,effect,nativeSource);
        if(accepted&&target==victim&&attacker instanceof Player p&&p.level()==victim.level()){
            String id=BotaniaDirectActions.id(p,p.level(),stack);
            if("extrabotany:magic_finger".equals(id))BotaniaDirectActions.completed(p,p.level(),id,Evidence.NATIVE_EFFECT_ACCEPTED);
        }
        return accepted;
    }
}
