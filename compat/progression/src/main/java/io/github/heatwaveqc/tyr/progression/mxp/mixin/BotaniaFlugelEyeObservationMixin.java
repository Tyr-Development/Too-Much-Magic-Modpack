package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.phys.Vec3;

/** Real arrival after the native charge/owner/payment gates, not binding or startUsingItem. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.relic.EyeOfTheFlugelItem",remap=false)
public abstract class BotaniaFlugelEyeObservationMixin {
    @WrapOperation(method="finishUsingItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;teleportTo(DDD)V"),require=0,remap=false)
    private void tyr$arrive(LivingEntity actor,double x,double y,double z,Operation<Void> original,ItemStack stack,Level level,LivingEntity user){
        Vec3 before=actor.position();
        original.call(actor,x,y,z);
        if(actor==user&&actor instanceof Player p&&p.level()==level&&!before.equals(p.position())&&p.position().distanceToSqr(x,y,z)<1e-6){
            String id=BotaniaDirectActions.id(p,level,stack);
            if("botania:flugel_eye".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        }
    }
}
