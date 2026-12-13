package io.github.heatwaveqc.tyr.progression.foundation;

/** Ars has a zero-base attribute and an earned native ADD_VALUE reference.
 * Add a configured share of that reference, not a share of gear or prior bonuses. */
public final class ArsResourceMath {
    private ArsResourceMath(){}
    public static final int STORAGE_HEADROOM=Integer.MAX_VALUE/4;
    public static double capacity(double nativeValue,double earnedBase,double rate){
        if(!Double.isFinite(nativeValue)||nativeValue<=0||
           !Double.isFinite(earnedBase)||earnedBase<=0)return nativeValue;
        double bonus=earnedBase*MagicSkillMath.cap(rate,MagicSkillMath.LARGE_PERSONAL_CAPACITY_LIMIT);
        if(!Double.isFinite(bonus)||bonus<=0)return nativeValue;
        double value=nativeValue+bonus;
        if(!Double.isFinite(value))return nativeValue;
        return Math.min(Math.max(nativeValue,STORAGE_HEADROOM),value);
    }
}
