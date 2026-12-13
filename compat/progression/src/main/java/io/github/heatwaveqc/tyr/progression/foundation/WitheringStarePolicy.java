package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** The historical Withering Stare targeting and cadence policy. */
public record WitheringStarePolicy(double range,String selector) {
    public static WitheringStarePolicy decode(Definition.Effect effect){
        return new WitheringStarePolicy(Math.max(2,Math.min(24,
            ParameterValues.legacyNumber(effect,"range",20))),effect.selector());
    }
    public boolean due(int tick){return tick%20==0;}
    public double initialDistanceSquared(){return range*range;}
    public static boolean nearer(double squared,double nearest){return !(squared>=nearest||squared<0.1);}
    public static boolean aimed(double dot){return !(dot<0.985);}
    public static boolean fallbackDamage(boolean applied,boolean undead){return !applied&&undead;}
}
