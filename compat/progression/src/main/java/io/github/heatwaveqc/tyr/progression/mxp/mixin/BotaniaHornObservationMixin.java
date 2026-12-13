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

/** Only native held horn harvesting pulses. Multiple destroyed/changed blocks coalesce. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.HornItem",remap=false)
public abstract class BotaniaHornObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/HornItem;breakGrass(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V"),require=0,remap=false)
    private void tyr$blow(Level level,ItemStack stack,BlockPos pos,LivingEntity user,Operation<Void> original){
        if(!(user instanceof Player p)){original.call(level,stack,pos,user);return;}
        String id=BotaniaDirectActions.id(p,level,stack);
        tyr$scope.around(p,()->{original.call(level,stack,pos,user);return null;},
            ()->{if(id!=null&&id.startsWith("botania:horn_"))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="breakGrass(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z"),require=0,remap=false)
    private static boolean tyr$harvest(Level level,BlockPos pos,boolean drops,Operation<Boolean> original,Level castLevel,ItemStack stack,BlockPos center,LivingEntity actor){
        boolean accepted=original.call(level,pos,drops);
        tyr$scope.accept(actor,accepted&&level==castLevel&&actor.level()==level);
        return accepted;
    }
    @WrapOperation(method="breakGrass(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V",at=@At(value="INVOKE",target="Lvelrondevs/botania/api/block/HornHarvestable;harvestByHorn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;Lvelrondevs/botania/api/block/HornHarvestable$EnumHornType;Lnet/minecraft/world/entity/LivingEntity;)V"),require=0,remap=false)
    private static void tyr$special(@Coerce Object harvestable,Level level,BlockPos pos,ItemStack stack,@Coerce Object type,LivingEntity actor,Operation<Void> original){
        BlockState before=level.getBlockState(pos);
        original.call(harvestable,level,pos,stack,type,actor);
        tyr$scope.accept(actor,actor.level()==level&&!before.equals(level.getBlockState(pos)));
    }
}
