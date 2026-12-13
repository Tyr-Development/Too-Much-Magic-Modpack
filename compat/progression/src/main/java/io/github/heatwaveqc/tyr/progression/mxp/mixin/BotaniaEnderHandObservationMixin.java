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
import net.minecraft.world.MenuProvider;
import java.util.OptionalInt;

/** Accepted menu, including another player's ender inventory, not binding or resource-provider operation. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.EnderHandItem",remap=false)
public abstract class BotaniaEnderHandObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;"),require=0,remap=false)
    private OptionalInt tyr$self(Player opener,MenuProvider menu,Operation<OptionalInt> original,Level level,Player actor,InteractionHand hand){
        String id=BotaniaDirectActions.id(actor,level,actor.getItemInHand(hand));
        OptionalInt accepted=original.call(opener,menu);
        if(accepted.isPresent()&&opener==actor&&"botania:ender_hand".equals(id))
            BotaniaDirectActions.completed(actor,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
    @WrapOperation(method="interactLivingEntity(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;"),require=0,remap=false)
    private OptionalInt tyr$other(Player opener,MenuProvider menu,Operation<OptionalInt> original,ItemStack stack,Player actor,LivingEntity target,InteractionHand hand){
        Level level=actor.level();String id=BotaniaDirectActions.id(actor,level,stack);
        OptionalInt accepted=original.call(opener,menu);
        if(accepted.isPresent()&&opener==actor&&target.level()==level&&"botania:ender_hand".equals(id))
            BotaniaDirectActions.completed(actor,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
