package io.github.heatwaveqc.tmm.economy.mixin;

import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import io.github.heatwaveqc.tmm.economy.encounters.ApotheosisEncounterBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Enforce on server selection and direct callers, including higher-tier bypasses. */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.apotheosis.tiers.WorldTier", remap = false)
public abstract class ApotheosisEncounterTierMixin {
    @Inject(method = "isUnlocked", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private static void tmm$checkUnlock(Player player, WorldTier tier, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer p && !(p instanceof FakePlayer) && tier != WorldTier.HAVEN && !ApotheosisEncounterBridge.mayActivate(p, tier))
            cir.setReturnValue(false);
    }
    @Inject(method = "setTier", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private static void tmm$checkSelection(Player player, WorldTier tier, CallbackInfo ci) {
        if (player instanceof ServerPlayer p && !(p instanceof FakePlayer) && tier != WorldTier.HAVEN && !ApotheosisEncounterBridge.mayActivate(p, tier))
            ci.cancel();
    }
}
