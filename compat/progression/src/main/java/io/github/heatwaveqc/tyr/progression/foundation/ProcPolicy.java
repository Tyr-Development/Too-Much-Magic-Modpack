package io.github.heatwaveqc.tyr.progression.foundation;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Existing proc validation and occurrence-keyed cooldown policy. */
public record ProcPolicy(double chance,Cooldown cooldown){
    public record Cooldown(int ticks,boolean persistent){}
    public static Cooldown cooldown(Map<String,String> p){
        return new Cooldown(ParameterValues.integer(p,"cooldown_ticks",0,0,72000),
            ParameterValues.bool(p,"persistent_cooldown",false));
    }
    public static ProcPolicy decode(Map<String,String> p){
        if(!Set.of("melee","projectile","any").contains(p.getOrDefault("delivery","any")))
            throw new IllegalArgumentException("Invalid delivery");
        return new ProcPolicy(ParameterValues.number(p,"chance",1,0,1),cooldown(p));
    }
    public static String savedKey(String occurrence){
        return "tyr_progression:proc/"+UUID.nameUUIDFromBytes(occurrence.getBytes(StandardCharsets.UTF_8));
    }
    public static boolean coolingDown(long now,long until,int delay){
        return now<until&&until-now<=delay;
    }
}
