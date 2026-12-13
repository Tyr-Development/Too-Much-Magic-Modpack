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

/** Native key skill handler, not packet receipt or reactive damage handler. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.handler.FlamescionHandler",remap=false)
public abstract class ExtraBotanyKeySkillObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="dash(Lnet/minecraft/world/entity/player/Player;)Z",require=0,remap=false)
    private static boolean tyr$dash(Player p,Operation<Boolean> original){
        Level level=p.level();String id=BotaniaDirectActions.id(p,level,p.getMainHandItem());
        return tyr$scope.around(p,()->original.call(p),()->{if("extrabotany:flamescion_weapon".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="dash(Lnet/minecraft/world/entity/player/Player;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;teleportTo(DDD)V"),require=0,remap=false)
    private static void tyr$move(Player p,double x,double y,double z,Operation<Void> original,Player actor){
        Vec3 before=p.position();Level level=p.level();original.call(p,x,y,z);
        tyr$scope.accept(actor,p==actor&&p.level()==level&&!before.equals(p.position())&&p.position().distanceToSqr(x,y,z)<1e-6);
    }
    @WrapOperation(method="dash(Lnet/minecraft/world/entity/player/Player;)Z",at=@At(value="INVOKE",target="Lvelrondevs/extrabotany/common/handler/DamageHandler;flameAttack(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/player/Player;F)Z"),require=0,remap=false)
    private static boolean tyr$hit(@Coerce Object handler,Entity target,Player p,float damage,Operation<Boolean> original,Player actor){
        boolean accepted=original.call(handler,target,p,damage);tyr$scope.accept(actor,accepted&&p==actor&&p.level()==target.level());return accepted;
    }
    @WrapOperation(method="useUltimate(Lnet/minecraft/world/entity/player/Player;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$ult(Level level,Entity projectile,Operation<Boolean> original,Player p){
        String id=BotaniaDirectActions.id(p,level,p.getMainHandItem());boolean accepted=original.call(level,projectile);
        if(accepted&&projectile.level()==level&&"extrabotany:flamescion_weapon".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
