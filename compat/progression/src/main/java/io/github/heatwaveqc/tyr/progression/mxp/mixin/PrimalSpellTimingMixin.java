package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** 6.0.7 SpellManager owns the shared SPELL cooldown and native sync; DEATH_SAVE is separate. */
@Pseudo
@Mixin(targets="com.verdantartifice.primalmagick.common.spells.SpellManager",remap=false)
public abstract class PrimalSpellTimingMixin {
    @WrapMethod(method="setCooldown(Lnet/minecraft/world/entity/player/Player;I)V",require=0,remap=false)
    private static void tyr$spellCooldown(Player player,int ticks,Operation<Void> original){
        original.call(player,NativeSpellTiming.cooldown(player,"primalmagick:spell",ticks));
    }
}
