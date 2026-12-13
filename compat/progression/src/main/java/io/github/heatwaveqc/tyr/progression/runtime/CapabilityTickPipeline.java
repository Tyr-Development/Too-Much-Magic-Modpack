package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;

/** Ordered early player-tick stages. Ordering is a shared invariant, not capability logic.
 * Each stage resolves live eligibility afresh: earlier inventory/mode/effect writes
 * may change whether a later stage is eligible. Do not cache a whole tick's active list.
 */
final class CapabilityTickPipeline {
    private CapabilityTickPipeline(){}
    static void tick(ServerPlayer p){
        // Maintenance, then inventory restrictions (reserved slot before armor).
        EffectHandlers.tickRoute(p,EffectHandlers.RESERVED_FIST);
        EffectHandlers.tickRoute(p,EffectHandlers.ARMOR_LOCK);
        // Entitlement projection and shared/native settlements.
        VirtualElytra.reconcile(p);
        HungerRuntime.tick(p);
        EffectHandlers.tickRoute(p,EffectHandlers.GAZE);
        EffectHandlers.tickRoute(p,EffectHandlers.WATER_SURFACE);
        MovementRuntime.glide(p);
        // Ordeal protection must be updated before purification can remove effects.
        OrdealRuntime.tick(p);
        EffectHandlers.tickRoute(p,EffectHandlers.BEFORE_PURIFICATION);
        EffectHandlers.tickRoute(p,EffectHandlers.PURIFICATION);
    }
}
