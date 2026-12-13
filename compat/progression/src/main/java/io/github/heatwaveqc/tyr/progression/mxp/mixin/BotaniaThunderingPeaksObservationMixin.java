package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.damagesource.DamageSource;

/** Group actual accepted main and chained damage in the native held pulse; visual lightning does not count. */
@Pseudo
@Mixin(targets="velrondevs.botania.module.botaniaextras.item.ThunderingPeaksRodItem",remap=false)
public abstract class BotaniaThunderingPeaksObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",require=0,remap=false)
    private void tyr$pulse(Level level,LivingEntity user,ItemStack stack,int duration,Operation<Void> original){
        if(!(user instanceof Player p)||!p.isUsingItem()||p.getUseItem()!=stack){original.call(level,user,stack,duration);return;}
        String id=BotaniaDirectActions.id(p,level,stack);
        tyr$scope.around(p,()->{original.call(level,user,stack,duration);return null;},
            ()->{if("botania:thundering_peaks_rod".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=0,remap=false)
    private boolean tyr$main(LivingEntity victim,DamageSource source,float damage,Operation<Boolean> original){
        boolean accepted=original.call(victim,source,damage);
        Entity actor=source.getEntity();
        tyr$scope.accept(actor,accepted&&actor!=null&&actor.level()==victim.level());
        return accepted;
    }
    @WrapOperation(method="chain(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;DIFLit/unimi/dsi/fastutil/ints/IntList;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=0,remap=false)
    private static boolean tyr$chain(LivingEntity victim,DamageSource source,float damage,Operation<Boolean> original){
        boolean accepted=original.call(victim,source,damage);
        Entity actor=source.getEntity();
        tyr$scope.accept(actor,accepted&&actor!=null&&actor.level()==victim.level());
        return accepted;
    }
}
