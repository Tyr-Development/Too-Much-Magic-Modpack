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
import net.minecraft.world.level.block.state.BlockState;

/** Group accepted blocks in one actual terraforming operation. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.TerraFirmaRodItem",remap=false)
public abstract class BotaniaTerraFirmaObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="terraform(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",require=0,remap=false)
    private void tyr$terraform(ItemStack stack,Level level,Player player,Operation<Void> original){
        String id=BotaniaDirectActions.id(player,level,stack);
        tyr$scope.around(player,()->original.call(stack,level,player),
            ()->{if("botania:terraform_rod".equals(id))BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="terraform(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),require=0,remap=false)
    private boolean tyr$block(Level level,BlockPos pos,BlockState state,Operation<Boolean> original,ItemStack stack,Level castLevel,Player player){
        boolean accepted=original.call(level,pos,state);
        tyr$scope.accept(player,accepted&&level==castLevel&&player.level()==level);
        return accepted;
    }
}
