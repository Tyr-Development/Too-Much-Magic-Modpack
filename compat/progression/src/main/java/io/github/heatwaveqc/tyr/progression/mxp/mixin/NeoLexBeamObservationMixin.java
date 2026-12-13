package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NeoDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.Entity;

/** Only the native directed beam, admitted by CommonEventHandler.isBeaming/active mainhand.
 * A beam attack invocation is not a confirmed hit. Mining requires native destroyBlock success. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.common.item.soul.LexVitaeItem",remap=false)
public abstract class NeoLexBeamObservationMixin {
    @WrapOperation(method="fireBeam(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;attack(Lnet/minecraft/world/entity/Entity;)V"),require=0,remap=false)
    private static void tyr$attack(Player attacker,Entity target,Operation<Void> original,Level level,Player actor,ItemStack stack){
        original.call(attacker,target);
        if(attacker==actor&&target.level()==level&&actor.getMainHandItem()==stack)
            NeoDirectActions.equipment(actor,level,stack,"neovitae:lex_vitae",Evidence.NATIVE_EFFECT_RETURN);
    }
    @WrapOperation(method="fireBeam(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayerGameMode;destroyBlock(Lnet/minecraft/core/BlockPos;)Z"),require=0,remap=false)
    private static boolean tyr$mine(ServerPlayerGameMode mode,BlockPos pos,Operation<Boolean> original,Level level,Player actor,ItemStack stack){
        boolean result=original.call(mode,pos);
        if(result&&actor instanceof ServerPlayer p&&p.gameMode==mode&&p.getMainHandItem()==stack)
            NeoDirectActions.equipment(actor,level,stack,"neovitae:lex_vitae",Evidence.NATIVE_EFFECT_ACCEPTED);
        return result;
    }
}
