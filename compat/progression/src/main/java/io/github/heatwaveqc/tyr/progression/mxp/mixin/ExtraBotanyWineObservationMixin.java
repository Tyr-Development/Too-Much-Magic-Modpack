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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ExtraBotanyArchiveIdentity;
import net.minecraft.world.effect.MobEffect;

/** Standalone and copied renewable brew, one observation per actual accepted drink effect. */
@Pseudo
@Mixin(targets={"velrondevs.extrabotany.common.item.brew.InfiniteWineItem","velrondevs.extrabotany.common.item.relic.void_archives.variants.InfiniteWine"},remap=false)
public abstract class ExtraBotanyWineObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="finishUsingItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;",require=0,remap=false)
    private ItemStack tyr$drink(ItemStack stack,Level level,LivingEntity user,Operation<ItemStack> original){
        if(!(user instanceof Player p))return original.call(stack,level,user);
        String id=BotaniaDirectActions.id(p,level,stack);
        boolean known="extrabotany:infinite_wine".equals(id)||ExtraBotanyArchiveIdentity.selected(p,level,stack,"infinite_wine");
        return tyr$scope.around(p,()->original.call(stack,level,user),()->{if(known)BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_RETURN);});
    }
    @WrapOperation(method="finishUsingItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),require=0,remap=false)
    private boolean tyr$effect(LivingEntity target,MobEffectInstance effect,Operation<Boolean> original,ItemStack stack,Level level,LivingEntity user){
        boolean accepted=original.call(target,effect);tyr$scope.accept(user,accepted&&target==user&&target.level()==level);return accepted;
    }
    @WrapOperation(method="finishUsingItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;",at=@At(value="INVOKE",target="Lnet/minecraft/world/effect/MobEffect;applyInstantenousEffect(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;ID)V"),require=0,remap=false)
    private void tyr$instant(MobEffect effect,Entity direct,Entity indirect,LivingEntity target,int amplifier,double intensity,Operation<Void> original,ItemStack stack,Level level,LivingEntity user){
        original.call(effect,direct,indirect,target,amplifier,intensity);
        tyr$scope.accept(user,target==user&&target.level()==level);
    }
}
