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

/** After scroll placement has initialized the fresh tile owner and catalysts. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.boundary.BoundarySpellScroll$1",remap=false)
public abstract class MahouEnclosureScrollArmMixin {
    @WrapOperation(method="run()V",at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/tile/MahoujinTileEntity;setCatalysts(Lstepsword/mahoutsukai/util/UnorderedList;)V"),require=0,remap=false)
    private void tyr$arm(@Coerce Object tile,@Coerce Object catalysts,Operation<Void> original){
        original.call(tile,catalysts);
        Object actor=MxpReflect.field(this,"val$player");
        if(tile instanceof MahouEnclosureArm armed&&actor instanceof Player p)armed.tyr$armEnclosure(p);
    }
}
