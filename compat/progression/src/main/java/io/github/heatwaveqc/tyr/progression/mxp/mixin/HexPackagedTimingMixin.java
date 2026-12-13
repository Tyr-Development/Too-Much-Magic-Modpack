package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Only the packaged spell item's native post-execution cooldown; no glyph/VM or circle changes. */
@Pseudo
@Mixin(targets="at.petrak.hexcasting.common.items.magic.ItemPackagedHex",remap=false)
public abstract class HexPackagedTimingMixin {
    @WrapOperation(method="use",at=@At(value="INVOKE",target="Lat/petrak/hexcasting/common/items/magic/ItemPackagedHex;cooldown()I"),require=0,remap=false)
    private int tyr$packagedCooldown(@Coerce Object item,Operation<Integer> original,
        Level world,Player caster,InteractionHand hand){
        return NativeSpellTiming.cooldown(caster,"hexcasting:packaged_hex",original.call(item));
    }
}
