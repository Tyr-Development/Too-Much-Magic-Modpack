package io.github.heatwaveqc.tmm.economy.mixin;

import io.github.heatwaveqc.tmm.economy.encounters.BornInChaosTierBridge;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Exact pinned 1.7.6 age comparison sites; require the audited call count. */
@Pseudo
@Mixin(targets = {"net.mcreator.borninchaosv.procedures.BadFeelingactivationProcedure"}, remap = false)
public abstract class BornChaosBadFeelingMixin {
    @Redirect(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;dayTime()J"),
        require = 4, allow = 4, remap = false)
    private static long tmm$tierAge(LevelAccessor receiver) {
        return 0L; // Remove obsolete world-birthday warnings, not creature sounds.
    }
}
