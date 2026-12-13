package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.Holder;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Observe deliberate probability buff application, not designation changes or ordinary damage. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.rulebreaker.RuleBreaker",remap=false)
public abstract class MahouRuleBreakerObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/util/EffectUtil;buff(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/core/Holder;ZI)V"),require=0,remap=false)
    private void tyr$self(LivingEntity target,Holder<MobEffect> effect,boolean ambient,int duration,Operation<Void> original){
        original.call(target,effect,ambient,duration);
        if(target instanceof Player p&&p.hasEffect(effect))MahouDirectActions.completed(p,"mahoutsukai:rule_breaker",Evidence.NATIVE_EFFECT_ACCEPTED);
    }
    @WrapOperation(method="ruleBreakerLivingHurt(Lnet/neoforged/neoforge/event/entity/living/LivingIncomingDamageEvent;)V",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/util/EffectUtil;buff(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/core/Holder;ZI)V"),require=0,remap=false)
    private static void tyr$other(LivingEntity target,Holder<MobEffect> effect,boolean ambient,int duration,Operation<Void> original,LivingIncomingDamageEvent event){
        original.call(target,effect,ambient,duration);
        if(event.getSource().getEntity() instanceof Player p&&target==event.getEntity()&&p.level()==target.level()&&target.hasEffect(effect))
            MahouDirectActions.completed(p,"mahoutsukai:rule_breaker",Evidence.NATIVE_EFFECT_ACCEPTED);
    }
}
