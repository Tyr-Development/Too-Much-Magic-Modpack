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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Native true is not protection acceptance: use the actual placement or spawn result. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.api.sigil.effects.BloodLightSigilEffect",remap=false)
public abstract class NeoBloodLightObservationMixin {
    @WrapOperation(method="tryPlace(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;)Z",
        at=@At(value="INVOKE",target="Lcom/breakinblocks/neovitae/util/helper/BlockProtectionHelper;tryPlaceBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)Z"),require=0,remap=false)
    private boolean tyr$place(Level level,BlockPos pos,BlockState state,Player actor,Operation<Boolean> original){
        boolean accepted=original.call(level,pos,state,actor);
        NeoDirectActions.accepted(actor,level,accepted);
        return accepted;
    }
    @WrapOperation(method="useOnAir(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$light(Level level,Entity entity,Operation<Boolean> original,Level castLevel,Player actor){
        boolean accepted=original.call(level,entity);
        NeoDirectActions.accepted(actor,level,accepted&&level==castLevel&&entity.level()==level);
        return accepted;
    }
}
