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

/** Actual paid explosion invocation, not the circle construction or beam upkeep. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.mystic.MysticStaff.MysticStaff",remap=false)
public abstract class MahouStaffExplosionObservationMixin {
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/item/spells/mystic/MysticStaff/Bakuretsu;explosionA(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V"),require=0,remap=false)
    private void tyr$explosion(@Coerce Object explosion,Level level,Player player,Operation<Void> original){
        original.call(explosion,level,player);
        if(level==player.level())MahouDirectActions.completed(player,"mahoutsukai:mystic_staff",Evidence.NATIVE_EFFECT_RETURN);
    }
}
