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

/** Aggregate one funded bow release across all accepted bursts. No charge or target impact. */
@Pseudo
@Mixin(targets={"velrondevs.extrabotany.common.item.relic.FailnaughtItem","velrondevs.extrabotany.common.item.relic.void_archives.variants.Failnaught"},remap=false)
public abstract class ExtraBotanyFailnaughtObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",require=0,remap=false)
    private void tyr$release(ItemStack stack,Level level,LivingEntity user,int duration,Operation<Void> original){
        if(!(user instanceof Player p)){original.call(stack,level,user,duration);return;}
        String id=BotaniaDirectActions.id(p,level,stack);
        boolean observed="extrabotany:failnaught".equals(id)||io.github.heatwaveqc.tyr.progression.mxp.hooks.ExtraBotanyArchiveIdentity.selected(p,level,stack,"failnaught");
        tyr$scope.around(p,()->{original.call(stack,level,user,duration);return null;},
            ()->{if(observed)BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$burst(Level level,Entity projectile,Operation<Boolean> original,ItemStack stack,Level castLevel,LivingEntity actor){
        boolean accepted=original.call(level,projectile);
        tyr$scope.accept(actor,accepted&&level==castLevel&&actor.level()==level&&projectile.level()==level);
        return accepted;
    }
}
