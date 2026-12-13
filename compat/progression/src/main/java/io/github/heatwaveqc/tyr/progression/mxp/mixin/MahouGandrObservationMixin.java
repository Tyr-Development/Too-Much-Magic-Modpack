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

/** Projectile preparation is not a cast; only the native fired projectile movement. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.secret.GandrSpellScroll",remap=false)
public abstract class MahouGandrObservationMixin {
    @WrapOperation(method="doSpell(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;Lnet/minecraft/world/item/ItemStack;)Z",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/entity/mahoujin/GandrEntity;setDeltaMovement(DDD)V"),require=0,remap=false)
    private void tyr$released(@Coerce Object projectile,double x,double y,double z,Operation<Void> original,Player player){
        original.call(projectile,x,y,z);
        if(projectile instanceof Entity e&&MahouDirectActions.liveOwned(e,player))
            MahouDirectActions.completed(player,"mahoutsukai:scroll_gandr",Evidence.NATIVE_EFFECT_ACCEPTED);
    }
}
