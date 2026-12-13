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

/** Native funded weapon creation, not charging animation or eventual projectile hits. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.relic.KeyOfTheKingsLawItem",remap=false)
public abstract class BotaniaKingsLawObservationMixin {
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$weapon(Level level,Entity weapon,Operation<Boolean> original,Level castLevel,LivingEntity actor,ItemStack stack){
        boolean accepted=original.call(level,weapon);
        if(accepted&&actor instanceof Player p&&level==castLevel&&weapon.level()==level){
            String id=BotaniaDirectActions.id(p,level,stack);
            if("botania:king_key".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        }
        return accepted;
    }
}
