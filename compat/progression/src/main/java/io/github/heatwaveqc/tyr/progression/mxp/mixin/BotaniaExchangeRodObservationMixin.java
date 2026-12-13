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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import org.spongepowered.asm.mixin.Unique;

/** An accepted native exchange, whether immediate or queued; never the template setup. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.ShiftingCrustRodItem",remap=false)
public abstract class BotaniaExchangeRodObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapOperation(method={"onLeftClick(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/InteractionResult;","inventoryTick(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V"},
        at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/rod/ShiftingCrustRodItem;exchange(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/Item;)I"),require=0,remap=false)
    private int tyr$exchange(@Coerce Object rod,Level level,Player player,BlockPos pos,ItemStack stack,Item item,Operation<Integer> original){
        String id=BotaniaDirectActions.id(player,level,stack);
        return tyr$scope.around(player,()->original.call(rod,level,player,pos,stack,item),
            ()->{if("botania:exchange_rod".equals(id))BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_RETURN);});
    }
    @WrapOperation(method="exchange(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/Item;)I",
        at=@At(value="INVOKE",target="Lvelrondevs/botania/common/helper/PlayerHelper;substituteUse(Lnet/minecraft/world/item/context/UseOnContext;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/InteractionResult;"),require=0,remap=false)
    private InteractionResult tyr$place(UseOnContext context,ItemStack replacement,Operation<InteractionResult> original,Level level,Player player){
        var result=original.call(context,replacement);
        tyr$scope.accept(player,context.getPlayer()==player&&context.getLevel()==level&&result.consumesAction());
        return result;
    }
}
