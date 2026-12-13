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
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.BlockPos;
import java.util.List;
import org.spongepowered.asm.mixin.Unique;

/** One native plane-building operation, only if at least one placement was accepted. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.AstrolabeItem",remap=false)
public abstract class BotaniaAstrolabeObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="placeAllBlocks(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Z",require=0,remap=false)
    private boolean tyr$plane(ItemStack stack,Player player,InteractionHand hand,Operation<Boolean> original){
        Level level=player.level();String id=BotaniaDirectActions.id(player,level,stack);
        return tyr$scope.around(player,()->original.call(stack,player,hand),
            ()->{if("botania:astrolabe".equals(id))BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_RETURN);});
    }
    @WrapOperation(method="placeAllBlocks(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Z",
        at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/AstrolabeItem;placeBlockAndConsume(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/item/context/BlockPlaceContext;Lnet/minecraft/core/BlockPos;Ljava/util/List;)Z"),require=0,remap=false)
    private boolean tyr$placed(@Coerce Object item,ItemStack stack,Block block,BlockPlaceContext context,BlockPos pos,List<?> providers,Operation<Boolean> original,ItemStack rod,Player player){
        boolean accepted=original.call(item,stack,block,context,pos,providers);
        tyr$scope.accept(player,accepted&&context.getPlayer()==player&&context.getLevel()==player.level());
        return accepted;
    }
}
