package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.WaterBreathingPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;

/** Native adapter for the existing water_breathing effect ID. */
public final class WaterBreathingCapability implements EffectHandlers.Capability<WaterBreathingPolicy> {
    @Override public WaterBreathingPolicy decode(Definition.Effect effect) {
        return WaterBreathingPolicy.decode(effect);
    }

    @Override public EffectHandlers.Handler bind(WaterBreathingPolicy policy) {
        return new Bound(policy);
    }

    private record Bound(WaterBreathingPolicy policy) implements EffectHandlers.Handler {
        @Override public void tick(ServerPlayer player,Definition.Effect effect,int rank) {
            if(!player.isUnderWater())return;
            policy.airWrite(true,rank,player.tickCount,player.getAirSupply(),player.getMaxAirSupply())
                .ifPresent(player::setAirSupply);
        }
    }
}
