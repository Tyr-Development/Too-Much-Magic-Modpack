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

/** The accepted native player-fired burst, irrespective of its later lens effects. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.ManaBlasterItem",remap=false)
public abstract class BotaniaManaBlasterObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$fire(Level level,Entity burst,Operation<Boolean> original,Level castLevel,Player actor,InteractionHand hand){
        String id=BotaniaDirectActions.id(actor,level,actor.getItemInHand(hand));
        boolean accepted=original.call(level,burst);
        if(accepted&&level==castLevel&&burst.level()==level&&("botania:mana_gun".equals(id)||"extrabotany:silver_bullet".equals(id)))
            BotaniaDirectActions.completed(actor,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
