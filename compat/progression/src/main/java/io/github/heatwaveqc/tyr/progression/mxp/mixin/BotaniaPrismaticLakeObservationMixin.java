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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.context.UseOnContext;

/** Real rainbow light placement; removal, color/ink configuration are not creation. */
@Pseudo
@Mixin(targets="velrondevs.botania.module.botaniaextras.item.PrismaticLakeRodItem",remap=false)
public abstract class BotaniaPrismaticLakeObservationMixin {
    @WrapOperation(method="useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),require=0,remap=false)
    private boolean tyr$place(Level level,BlockPos pos,BlockState state,Operation<Boolean> original,UseOnContext context){
        String id=BotaniaDirectActions.id(context.getPlayer(),level,context.getItemInHand());
        boolean accepted=original.call(level,pos,state);
        if(accepted&&context.getLevel()==level&&"botania:prismatic_lake_rod".equals(id))
            BotaniaDirectActions.completed(context.getPlayer(),level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
