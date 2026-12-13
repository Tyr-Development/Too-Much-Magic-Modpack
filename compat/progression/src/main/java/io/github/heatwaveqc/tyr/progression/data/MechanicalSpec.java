package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import java.util.Set;

/** Shared pure parameter/math helpers and compatibility access to specialized schemas. */
public final class MechanicalSpec {
    private MechanicalSpec(){}
    public static final Set<String> TYPES=io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.types();
    public static boolean known(String type){return TYPES.contains(type);}
    public static double number(Map<String,String> p,String key,double fallback,double min,double max){
        return io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.number(p,key,fallback,min,max);
    }
    public static int integer(Map<String,String> p,String key,int fallback,int min,int max){
        return io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.integer(p,key,fallback,min,max);
    }
    public static boolean bool(Map<String,String> p,String key,boolean fallback){
        return io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.bool(p,key,fallback);
    }
    /** Compatibility API; actual schema rules live with the registered domain schemas. */
    public static void validate(Definition.Effect fx){
        FormEffectSpec.validate(fx);
        io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.validate(fx);
    }
    public static int fasterTimer(int ticks,double rate){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.fasterTimer(ticks,rate);}
    public static boolean crossesBelow(double before,double after,double threshold){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.crossesBelow(before,after,threshold);}
    public static int nextStreak(int prior,int cap,boolean sameSequence){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.nextStreak(prior,cap,sameSequence);}
    public static int increasedDuration(int ticks,double bonus){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.increasedDuration(ticks,bonus);}
    public static int reducedDuration(int ticks,double fraction){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.reducedDuration(ticks,fraction);}
    public static double unbreakingPrefilter(int actual,int virtual,boolean armor){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.unbreakingPrefilter(actual,virtual,armor);}
    public static double scaled(double amount,int rank,double cap){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.scaled(amount,rank,cap);}
    public static double heal(double perRank,int rank,double basis,double cap){return io.github.heatwaveqc.tyr.progression.foundation.EffectMath.heal(perRank,rank,basis,cap);}
}
