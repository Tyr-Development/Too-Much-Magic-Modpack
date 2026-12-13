package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Map;

/** Finite, non-instant native status lease configuration. */
public record StatusPolicy(String effect,int amplifier,int duration){
    public static StatusPolicy decode(Map<String,String> p){
        String id=p.getOrDefault("effect","");
        if(!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Status effect requires a registry ID");
        return new StatusPolicy(id,ParameterValues.integer(p,"amplifier",0,0,9),ParameterValues.integer(p,"duration_ticks",60,1,12000));
    }
    public boolean replace(int currentAmplifier,int currentDuration){
        return !(currentAmplifier>amplifier||currentAmplifier==amplifier&&currentDuration>=duration);
    }
}
