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
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;

/** Coalesce new or renewed bridge segments into one manual action. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.BifrostRodItem",remap=false)
public abstract class BotaniaBifrostRodObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",require=0,remap=false)
    private InteractionResultHolder<ItemStack> tyr$cast(Level level,Player player,InteractionHand hand,Operation<InteractionResultHolder<ItemStack>> original){
        String id=BotaniaDirectActions.id(player,level,player.getItemInHand(hand));
        return tyr$scope.around(player,()->original.call(level,player,hand),
            ()->{if("botania:rainbow_rod".equals(id))BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/rod/BifrostRodItem;placeBridgeSegment(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos$MutableBlockPos;I)Z"),require=0,remap=false)
    private boolean tyr$segment(Level level,BlockPos pos,BlockPos.MutableBlockPos cursor,int ticks,Operation<Boolean> original,Level castLevel,Player player){
        boolean accepted=original.call(level,pos,cursor,ticks);
        tyr$scope.accept(player,accepted&&level==castLevel&&player.level()==level);
        return accepted;
    }
}
