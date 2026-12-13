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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import java.util.function.Predicate;
import net.minecraft.world.level.block.state.BlockState;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.core.Direction;

/** Native mirrored placement completion and actual mirrored block changes. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.relic.RingOfLokiItem",remap=false)
public abstract class BotaniaLokiObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapOperation(method="onPlayerInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
        at=@At(value="INVOKE",target="Lvelrondevs/botania/common/advancements/LokiPlaceTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;I)V"),require=0,remap=false)
    private static void tyr$place(@Coerce Object trigger,ServerPlayer player,ItemStack ring,int count,Operation<Void> original){
        original.call(trigger,player,ring,count);
        if(count>0)tyr$completed(player,player.level(),ring,Evidence.NATIVE_EFFECT_RETURN);
    }
    @WrapMethod(method="breakOnAllCursors(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V",require=0,remap=false)
    private static void tyr$break(Player player,ItemStack tool,BlockPos pos,Direction face,Operation<Void> original){
        Object raw=MxpReflect.staticCall("velrondevs.botania.common.item.relic.RingOfLokiItem","getLokiRing",player);
        ItemStack ring=raw instanceof ItemStack s?s:ItemStack.EMPTY;
        Level level=player.level();
        tyr$scope.around(player,()->original.call(player,tool,pos,face),
            ()->tyr$completed(player,level,ring,Evidence.NATIVE_EFFECT_ACCEPTED));
    }
    @WrapOperation(method="breakOnAllCursors(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V",
        at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/equipment/tool/ToolCommons;removeBlockWithDrops(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/util/function/Predicate;)V"),require=0,remap=false)
    private static void tyr$block(Player player,ItemStack tool,Level level,BlockPos pos,Predicate<BlockState> test,Operation<Void> original){
        BlockState before=level.getBlockState(pos);
        original.call(player,tool,level,pos,test);
        tyr$scope.accept(player,player.level()==level&&!before.isAir()&&level.getBlockState(pos).isAir());
    }
    @Unique private static void tyr$completed(Player player,Level level,ItemStack ring,Evidence evidence){
        String id=BotaniaDirectActions.id(player,level,ring);
        if("botania:loki_ring".equals(id)||"botania:aesir_ring".equals(id))BotaniaDirectActions.completed(player,level,id,evidence);
    }
}
