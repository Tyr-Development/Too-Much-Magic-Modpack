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
import org.spongepowered.asm.mixin.injection.Coerce;

/** Native weapon projectile accepted, not charge animation, empty ammo or ordinary arrow handling. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.projection.WeaponProjectile.WeaponProjectileBow",remap=false)
public abstract class MahouWeaponBowObservationMixin {
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$shot(Level level,Entity projectile,Operation<Boolean> original,ItemStack bow,Level castLevel,LivingEntity actor){
        boolean accepted=original.call(level,projectile);
        if(accepted&&actor instanceof Player player&&level==castLevel&&level==player.level())
            MahouDirectActions.completed(player,"mahoutsukai:weapon_projectile_bow",Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
