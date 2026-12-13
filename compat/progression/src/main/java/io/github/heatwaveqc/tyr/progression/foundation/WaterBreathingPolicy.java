package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.OptionalInt;

/** Immutable configuration and pure legacy water-breathing rule. */
public record WaterBreathingPolicy(boolean fullBreathing) {
    public static WaterBreathingPolicy decode(Definition.Effect effect) {
        return new WaterBreathingPolicy(MechanicalSpec.bool(effect.params(),"full_breathing",false));
    }

    /** Empty means no air write; preserve cadence, clamping and negative drowning air. */
    public OptionalInt airWrite(boolean underwater,int rank,int tick,int air,int maxAir) {
        if(!underwater||rank<1)return OptionalInt.empty();
        if(rank>=2||fullBreathing)return OptionalInt.of(maxAir);
        return tick%5==0?OptionalInt.of(Math.min(maxAir,air+2)):OptionalInt.empty();
    }
}
