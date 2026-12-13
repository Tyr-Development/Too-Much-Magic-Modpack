package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouEnclosureArm;
import net.minecraft.core.BlockPos;

/** Fresh hand-drawn circle transformation only; a generic circle transform is not a cast. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.block.spells.Mahoujin",remap=false)
public abstract class MahouEnclosureCircleArmMixin {
    @WrapOperation(method="transformToSpell(Lstepsword/mahoutsukai/tile/MahoujinTileEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)V",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/tile/MahoujinTileEntity;setFay(Z)V"),require=0,remap=false)
    private void tyr$arm(@Coerce Object tile,boolean fay,Operation<Void> original,@Coerce Object old,Level level,Player actor,BlockPos pos){
        original.call(tile,fay);
        if(!fay&&tile!=old&&tile instanceof MahouEnclosureArm armed&&level.getBlockEntity(pos)==tile)armed.tyr$armEnclosure(actor);
    }
}
