package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.HungerExhaustion;
import io.github.heatwaveqc.tyr.progression.foundation.HungerEfficiencyPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;

/** Both existing IDs contribute to one shared exhaustion settlement. */
public final class HungerCapabilities {
    private HungerCapabilities(){}
    public enum Enabled { INSTANCE }
    public static final class Discipline implements EffectHandlers.Capability<Enabled> {
        @Override public Enabled decode(Definition.Effect effect){return Enabled.INSTANCE;}
        @Override public EffectHandlers.Handler bind(Enabled config){return new EffectHandlers.Handler(){
            @Override public void contributeExhaustion(HungerExhaustion.Contributions c,int rank){c.discipline();}
        };}
    }
    public static final class Efficiency implements EffectHandlers.Capability<HungerEfficiencyPolicy> {
        @Override public HungerEfficiencyPolicy decode(Definition.Effect effect){return HungerEfficiencyPolicy.decode(effect);}
        @Override public boolean supportsRankValues(){return true;}
        @Override public EffectHandlers.Handler bind(HungerEfficiencyPolicy config){return new EffectHandlers.Handler(){
            @Override public void contributeExhaustion(HungerExhaustion.Contributions c,int rank){c.addEfficiency(config.perRank(),rank);}
        };}
    }
}
