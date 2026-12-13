package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.UseOnContext;

/** Actual accepted flame ring entity creation, not right-click success or cooldown. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.HellsRodItem",remap=false)
public abstract class BotaniaHellsRodObservationMixin {
    @WrapOperation(method="useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$fire(Level level,Entity ring,Operation<Boolean> original,UseOnContext context){
        boolean accepted=original.call(level,ring);
        String id=BotaniaDirectActions.id(context.getPlayer(),level,context.getItemInHand());
        if(accepted&&context.getLevel()==level&&ring.level()==level&&"botania:fire_rod".equals(id))
            BotaniaDirectActions.completed(context.getPlayer(),level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
