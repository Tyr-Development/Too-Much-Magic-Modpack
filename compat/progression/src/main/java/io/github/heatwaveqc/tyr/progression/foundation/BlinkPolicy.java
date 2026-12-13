package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Historical Blink config and saved cooldown semantics; no new schema. */
public record BlinkPolicy(double range,long cooldown){
    public static BlinkPolicy decode(Definition.Effect e){
        return new BlinkPolicy(Math.min(32,Math.max(2,ParameterValues.legacyNumber(e,"range",16))),
            Math.max(1,Math.min(1200,(long)ParameterValues.legacyNumber(e,"cooldown_ticks",40))));
    }
    public boolean coolingDown(long now,String stored){
        long until=0;
        try{until=Long.parseLong(stored);}catch(NumberFormatException ignored){}
        return now<until&&until-now<=cooldown;
    }
}
