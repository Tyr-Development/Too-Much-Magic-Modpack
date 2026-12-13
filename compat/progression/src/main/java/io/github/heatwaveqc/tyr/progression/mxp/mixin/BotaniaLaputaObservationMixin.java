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
import net.minecraft.world.item.context.UseOnContext;

/** Only the initial native shard action, never follow-on burst chaining. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.LaputaShardItem",remap=false)
public abstract class BotaniaLaputaObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @Unique private static final Object tyr$initial=new Object();
    @WrapOperation(method="useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/LaputaShardItem;spawnFirstBurst(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V"),require=0,remap=false)
    private void tyr$start(@Coerce Object shard,Level level,BlockPos pos,ItemStack stack,Operation<Void> original,UseOnContext context){
        Player p=context.getPlayer();String id=BotaniaDirectActions.id(p,level,stack);
        tyr$scope.around(tyr$initial,()->{original.call(shard,level,pos,stack);return null;},
            ()->{if(context.getLevel()==level&&"botania:laputa_shard".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="spawnNextBurst(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;ZD)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$burst(Level level,Entity burst,Operation<Boolean> original){
        boolean accepted=original.call(level,burst);
        tyr$scope.accept(tyr$initial,accepted&&burst.level()==level);
        return accepted;
    }
}
