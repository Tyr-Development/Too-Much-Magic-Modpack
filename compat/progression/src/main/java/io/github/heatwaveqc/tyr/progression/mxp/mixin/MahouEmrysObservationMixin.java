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

/** Only focused player-held lightning creation, not passive zap or ordinary attacks. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.emrys.StaffEmrys",remap=false)
public abstract class MahouEmrysObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",require=0,remap=false)
    private void tyr$focused(Level level,LivingEntity actor,ItemStack held,int remaining,Operation<Void> original){
        if(!(actor instanceof Player p)||!MahouDirectActions.eligible(p)||p.level()!=level||!p.isUsingItem()||p.getUseItem()!=held){
            original.call(level,actor,held,remaining);return;
        }
        tyr$scope.around(p,()->original.call(level,actor,held,remaining),
            ()->MahouDirectActions.completed(p,"mahoutsukai:staff_emrys",Evidence.NATIVE_EFFECT_ACCEPTED));
    }
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$lightning(Level level,Entity lightning,Operation<Boolean> original,Level castLevel,LivingEntity actor){
        boolean accepted=original.call(level,lightning);
        tyr$scope.accept(actor,accepted&&level==castLevel&&actor.level()==level&&lightning.level()==level);
        return accepted;
    }
}
