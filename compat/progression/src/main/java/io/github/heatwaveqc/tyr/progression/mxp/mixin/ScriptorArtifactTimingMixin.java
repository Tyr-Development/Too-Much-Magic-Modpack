package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets="com.ssblur.scriptor.item.books.Artifact",remap=false)
public abstract class ScriptorArtifactTimingMixin {
    @WrapOperation(method="use",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemCooldowns;addCooldown(Lnet/minecraft/world/item/Item;I)V"),require=0,remap=false)
    private void tyr$artifactCooldown(ItemCooldowns cooldowns,Item item,int ticks,Operation<Void> original,
        Level level,Player player,InteractionHand hand){
        original.call(cooldowns,item,NativeSpellTiming.cooldown(player,"scriptor:artifact_spell",ticks));
    }
}
