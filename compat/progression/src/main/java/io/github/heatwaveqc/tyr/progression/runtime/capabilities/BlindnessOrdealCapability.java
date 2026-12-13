package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.BlindnessOrdealPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import io.github.heatwaveqc.tyr.progression.runtime.OrdealRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

public final class BlindnessOrdealCapability implements EffectHandlers.Capability<BlindnessOrdealPolicy>{
    public BlindnessOrdealPolicy decode(Definition.Effect e){return BlindnessOrdealPolicy.decode(e);}
    public EffectHandlers.Handler bind(BlindnessOrdealPolicy p){return new Bound(p);}
    private record Bound(BlindnessOrdealPolicy policy) implements EffectHandlers.Handler{
        @Override public void tick(ServerPlayer p,Definition.Effect e,int rank){OrdealRuntime.activeTick(p,policy);}
        @Override public void kill(ServerPlayer p,LivingDeathEvent event,Definition.Effect e,int rank){OrdealRuntime.activeKill(p,event,policy);}
    }
}
