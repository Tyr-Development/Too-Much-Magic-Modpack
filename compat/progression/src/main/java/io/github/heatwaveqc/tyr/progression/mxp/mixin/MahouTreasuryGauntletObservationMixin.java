package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import net.minecraft.world.phys.Vec3;

/** One effect observation per funded native gauntlet pulse with at least one accepted projectile or chain. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.projection.TreasuryProjection.TreasuryProjectionGauntlet",remap=false)
public abstract class MahouTreasuryGauntletObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",require=0,remap=false)
    private void tyr$held(Level level,LivingEntity actor,ItemStack stack,int duration,Operation<Void> original){
        if(!(actor instanceof Player p)||!MahouDirectActions.eligible(p)||p.level()!=level||!p.isUsingItem()||p.getUseItem()!=stack){
            original.call(level,actor,stack,duration);return;
        }
        tyr$scope.around(p,()->original.call(level,actor,stack,duration),
            ()->MahouDirectActions.completed(p,"mahoutsukai:treasury_projection_gauntlet",Evidence.NATIVE_EFFECT_ACCEPTED));
    }
    @WrapOperation(method="shootWeaponAt(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/util/RandomSource;F)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$shoot(Level level,Entity projectile,Operation<Boolean> original,ItemStack weapon,Level castLevel,Vec3 origin,LivingEntity caster){
        boolean accepted=original.call(level,projectile);
        tyr$scope.accept(caster,accepted&&level==castLevel&&caster.level()==level);
        return accepted;
    }
    @WrapOperation(method="behindShoot(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/util/RandomSource;F)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$behind(Level level,Entity projectile,Operation<Boolean> original,ItemStack weapon,Level castLevel,LivingEntity caster){
        boolean accepted=original.call(level,projectile);
        tyr$scope.accept(caster,accepted&&level==castLevel&&caster.level()==level);
        return accepted;
    }
    @WrapOperation(method="chains(Lnet/minecraft/world/entity/player/Player;ZII)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$chain(Level level,Entity chain,Operation<Boolean> original,Player caster){
        boolean accepted=original.call(level,chain);
        tyr$scope.accept(caster,accepted&&caster.level()==level);
        return accepted;
    }
}
