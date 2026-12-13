package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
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
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Deliberate use only; one invocation even if both invisibility and fog happen. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.secret.ripper.TheRipper",remap=false)
public abstract class MahouRipperObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",require=0,remap=false)
    private InteractionResultHolder<ItemStack> tyr$cast(Level level,Player p,InteractionHand hand,Operation<InteractionResultHolder<ItemStack>> original){
        if(!MahouDirectActions.eligible(p)||p.level()!=level)return original.call(level,p,hand);
        return tyr$scope.around(p,()->original.call(level,p,hand),
            ()->MahouDirectActions.completed(p,"mahoutsukai:theripper",Evidence.NATIVE_EFFECT_RETURN));
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/util/EffectUtil;buff(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/core/Holder;ZIZ)V",ordinal=0),require=0,remap=false)
    private void tyr$invis(LivingEntity target,Holder<MobEffect> effect,boolean ambient,int duration,boolean particles,Operation<Void> original){
        boolean before=target.hasEffect(effect);
        original.call(target,effect,ambient,duration,particles);
        if(target instanceof Player p)tyr$scope.accept(p,!before&&target.hasEffect(effect));
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/networking/PacketHandler;sendTracking(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"),require=0,remap=false)
    private void tyr$fog(Entity target,CustomPacketPayload packet,Operation<Void> original,Level level,Player p){
        original.call(target,packet);
        tyr$scope.accept(p,target.level()==level&&p.level()==level);
    }
}
