package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ExtraBotanyRelicSkillScope;

@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.relic.RelicSwordItem",remap=false)
public abstract class ExtraBotanyRelicDispatchObservationMixin {
    @WrapOperation(method="onLeftClick(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",at=@At(value="INVOKE",target="Lvelrondevs/extrabotany/common/item/relic/RelicSwordItem;useSkill(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$skill(@Coerce Object item,Player p,ItemStack stack,Entity target,Operation<Boolean> original){
        return ExtraBotanyRelicSkillScope.use(p,stack,()->original.call(item,p,stack,target));
    }
}
