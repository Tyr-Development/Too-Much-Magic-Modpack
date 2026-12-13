package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.WitheringStarePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;

/** Bind configuration without linking native entity hierarchy during parser tests. */
public final class WitheringStareCapability implements EffectHandlers.Capability<WitheringStarePolicy> {
    @Override public WitheringStarePolicy decode(Definition.Effect effect){return WitheringStarePolicy.decode(effect);}
    @Override public EffectHandlers.Handler bind(WitheringStarePolicy policy){return new Bound(policy);}
    private record Bound(WitheringStarePolicy policy) implements EffectHandlers.Handler {
        @Override public void tick(ServerPlayer p,Definition.Effect effect,int rank){WitheringStareNative.tick(p,policy);}
    }
}
