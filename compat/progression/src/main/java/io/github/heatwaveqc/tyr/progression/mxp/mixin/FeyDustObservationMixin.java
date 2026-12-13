package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.FeyWitchActionPolicy;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.FeyWitchDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Both actual native levitation branches; no credit for refused application or eating ordinary food. */
@Pseudo
@Mixin(targets="com.saphienyako.feywild.item.FeyDustItem",remap=false)
public abstract class FeyDustObservationMixin {
    @WrapOperation(method="interactLivingEntity(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),require=0,remap=false)
    private boolean tyr$levitate(LivingEntity target,MobEffectInstance effect,Operation<Boolean> original,ItemStack stack,Player p,LivingEntity victim,InteractionHand hand){
        Level level=p.level();
        String id=FeyWitchDirectActions.id(p,level,stack,"feywild");
        boolean accepted=original.call(target,effect);
        if(target==victim&&FeyWitchActionPolicy.dust(id,accepted,target.level()==level))
            FeyWitchDirectActions.completed(p,level,"feywild",id);
        return accepted;
    }
}
