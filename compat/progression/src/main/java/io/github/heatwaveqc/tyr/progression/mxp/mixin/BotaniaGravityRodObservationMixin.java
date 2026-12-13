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
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;

/** Paid manipulation and actual throw, not target selection or inventory expiry. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.ShadedMesaRodItem",remap=false)
public abstract class BotaniaGravityRodObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/helper/MathHelper;setEntityMotionFromVector(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;F)V"),require=0,remap=false)
    private void tyr$move(Entity target,Vec3 vector,float factor,Operation<Void> original,Level level,Player player,InteractionHand hand){
        Vec3 before=target.getDeltaMovement();
        original.call(target,vector,factor);
        Vec3 after=target.getDeltaMovement();
        if(target.level()==level&&BotaniaDirectPolicy.changedMotion(after.x,after.y,after.z,after.equals(before)))
            observe(player,level,player.getItemInHand(hand));
    }
    @WrapOperation(method="leftClick(Lnet/minecraft/world/entity/player/Player;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$throwItem(Level level,Entity item,Operation<Boolean> original,Player player){
        boolean accepted=original.call(level,item);
        if(accepted&&item.level()==level)observe(player,level,player.getMainHandItem());
        return accepted;
    }
    @WrapOperation(method="leftClick(Lnet/minecraft/world/entity/player/Player;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"),require=0,remap=false)
    private static void tyr$throwEntity(Entity target,Vec3 motion,Operation<Void> original,Player player){
        Vec3 before=target.getDeltaMovement();
        original.call(target,motion);
        Vec3 after=target.getDeltaMovement();
        if(target.level()==player.level()&&BotaniaDirectPolicy.changedMotion(after.x,after.y,after.z,after.equals(before)))
            observe(player,player.level(),player.getMainHandItem());
    }
    @org.spongepowered.asm.mixin.Unique private static void observe(Player player,Level level,ItemStack stack){
        String id=BotaniaDirectActions.id(player,level,stack);
        if("botania:gravity_rod".equals(id))BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
    }
}
