package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NeoDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.foundation.NeoSigilPolicy.Context;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Exact deliberate dispatch only. No serverTickActive, inventoryTick or Curio tick interception. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.common.item.sigil.SigilItem",remap=false)
public abstract class NeoSigilObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/api/sigil/ISigilEffect;useOnAir(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z"),require=0,remap=false)
    private boolean tyr$air(@Coerce Object effect,Level level,Player player,ItemStack stack,Operation<Boolean> original){
        return NeoDirectActions.effect(effect,level,player,stack,Context.AIR,()->original.call(effect,level,player,stack));
    }
    @WrapOperation(method="useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/api/sigil/ISigilEffect;useOnBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/phys/Vec3;)Z"),require=0,remap=false)
    private boolean tyr$block(@Coerce Object effect,Level level,Player player,ItemStack stack,BlockPos pos,Direction side,Vec3 hit,Operation<Boolean> original){
        return NeoDirectActions.effect(effect,level,player,stack,Context.BLOCK,()->original.call(effect,level,player,stack,pos,side,hit));
    }
    @WrapOperation(method="interactLivingEntity(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/api/sigil/ISigilEffect;useOnEntity(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$entity(@Coerce Object effect,Level level,Player player,ItemStack stack,Entity target,Operation<Boolean> original){
        return NeoDirectActions.effect(effect,level,player,stack,Context.ENTITY,()->original.call(effect,level,player,stack,target));
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/common/item/sigil/SigilItem;setActivatedState(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"),require=0,remap=false)
    private ItemStack tyr$toggle(@Coerce Object item,ItemStack stack,boolean on,Operation<ItemStack> original,Level level,Player player,InteractionHand hand,ItemStack selected){
        var start=on?NeoDirectActions.beforeToggle(item,stack,level,player):null;
        ItemStack result=original.call(item,stack,on);
        NeoDirectActions.afterToggle(item,stack,level,player,start);
        return result;
    }
}
