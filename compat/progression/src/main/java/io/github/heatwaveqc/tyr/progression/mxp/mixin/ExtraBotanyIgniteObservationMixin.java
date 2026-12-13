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

/** The native use branch that invokes ignite, separate from the void/buff branch. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.equipment.tool.FlamescionWeaponItem",remap=false)
public abstract class ExtraBotanyIgniteObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lvelrondevs/extrabotany/common/item/equipment/tool/FlamescionWeaponItem;ignite(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V"),require=0,remap=false)
    private void tyr$ignite(@Coerce Object item,Level level,Player p,Operation<Void> original,Level castLevel,Player actor,InteractionHand hand){
        String id=BotaniaDirectActions.id(p,level,p.getItemInHand(hand));
        tyr$scope.around(p,()->{original.call(item,level,p);return null;},
            ()->{if(actor==p&&level==castLevel&&"extrabotany:flamescion_weapon".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="ignite(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"),require=0,remap=false)
    private void tyr$lift(Player p,Vec3 velocity,Operation<Void> original,Level level,Player actor){
        Vec3 before=p.getDeltaMovement();original.call(p,velocity);Vec3 after=p.getDeltaMovement();
        tyr$scope.accept(actor,p==actor&&p.level()==level&&BotaniaDirectPolicy.changedMotion(after.x,after.y,after.z,after.equals(before)));
    }
    @WrapOperation(method="ignite(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),require=0,remap=false)
    private boolean tyr$buff(Player p,MobEffectInstance effect,Operation<Boolean> original,Level level,Player actor){
        boolean accepted=original.call(p,effect);tyr$scope.accept(actor,accepted&&p==actor&&p.level()==level);return accepted;
    }
}
