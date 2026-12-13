package io.github.heatwaveqc.tmm.economy.mixin;

import io.github.heatwaveqc.tmm.economy.encounters.ApotheosisEncounterBridge;
import io.github.heatwaveqc.tmm.economy.encounters.EncounterEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ambient horde only; preserve the native world timer, patrol checks and separate operator command. */
@Pseudo
@Mixin(targets = "com.lion.graveyard.entities.horde.GraveyardHordeSpawner", remap = false)
public abstract class GraveyardHordeEncounterMixin {
    private static final int MINIMUM = 2; // Provisional Ascent threshold for unsolicited hordes.
    @Redirect(method = "tick(Lnet/minecraft/server/level/ServerLevel;ZZ)I",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSpectator()Z"),
        require = 1, allow = 1, remap = false)
    private boolean tmm$skipIneligiblePlayer(Player candidate) {
        return candidate.isSpectator() || !(candidate instanceof ServerPlayer p)
            || ApotheosisEncounterBridge.effectiveTier(p) < MINIMUM;
    }
    @Inject(method = "spawnHordeEntity(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;ZZ)Z",
        at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void tmm$checkSpawnPosition(ServerLevel world, BlockPos pos, RandomSource random,
        boolean captain, boolean illagerSpawn, CallbackInfoReturnable<Boolean> cir) {
        if (EncounterEvents.nearbyTier(world, pos.getX(), pos.getY(), pos.getZ()) < MINIMUM)
            cir.setReturnValue(false);
    }
    @ModifyArg(method = "spawnHordeEntity(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;ZZ)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"),
        index = 0, require = 1, allow = 1, remap = false)
    private Entity tmm$recordAmbientHorde(Entity entity) {
        if (entity instanceof Mob mob && mob.level() instanceof ServerLevel world) {
            int tier = EncounterEvents.nearbyTier(world, mob.getX(), mob.getY(), mob.getZ());
            EncounterEvents.markAmbient(mob, MINIMUM, tier);
        }
        return entity;
    }
}
