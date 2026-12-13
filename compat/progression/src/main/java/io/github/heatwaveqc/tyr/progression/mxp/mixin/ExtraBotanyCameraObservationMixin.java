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
import net.minecraft.world.entity.projectile.Projectile;

/** Standalone and copied capture share this exact terminal effect, not preview glowing. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.relic.CameraItem",remap=false)
public abstract class ExtraBotanyCameraObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="executeCapture(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",require=0,remap=false)
    private static InteractionResultHolder<ItemStack> tyr$capture(Level level,Player p,InteractionHand hand,Operation<InteractionResultHolder<ItemStack>> original){
        ItemStack held=p.getItemInHand(hand);
        String id=BotaniaDirectActions.id(p,level,held);
        boolean known="extrabotany:camera".equals(id)||ExtraBotanyArchiveIdentity.selected(p,level,held,"camera");
        return tyr$scope.around(p,()->original.call(level,p,hand),()->{
            if(known)BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        });
    }
    @WrapOperation(method="executeCapture",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),require=0,remap=false)
    private static boolean tyr$freeze(LivingEntity target,MobEffectInstance effect,Operation<Boolean> original,Level level,Player p){
        boolean accepted=original.call(target,effect);tyr$scope.accept(p,accepted&&target.level()==level&&p.level()==level);return accepted;
    }
    @WrapOperation(method="executeCapture",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/Projectile;remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V"),require=0,remap=false)
    private static void tyr$remove(Projectile target,Entity.RemovalReason reason,Operation<Void> original,Level level,Player p){
        boolean before=target.isRemoved();original.call(target,reason);
        tyr$scope.accept(p,!before&&target.isRemoved()&&target.level()==level&&p.level()==level);
    }
}
