package io.github.heatwaveqc.tyr.progression.foundation;

/** Integer native timing units; no reduction of native free/instant operations into a new charge. */
public final class NativeTimingMath {
    private NativeTimingMath(){}
    public static final double LIMIT=.95;
    /** A native comparison elapsed > threshold admits first cast at threshold+1. */
    public static int strictThreshold(int threshold,double rate){
        if(threshold<0||threshold==Integer.MAX_VALUE)return threshold;
        return (int)MagicSkillMath.reduce((long)threshold+1,rate,LIMIT)-1;
    }
    /** Scriptor 2.0.14 converts raw cost to ticks by dividing by Silver Tongue then multiplying by .2.
     * Preserve an originally positive actual tick, and leave an originally sub-tick cost unchanged. */
    public static long scriptorCost(long raw,long divisor,double rate){
        if(raw<=0||divisor<1||divisor>Integer.MAX_VALUE+2L)return raw;
        long minimum=5L*divisor;
        if(raw<minimum)return raw;
        return Math.min(raw,Math.max(minimum,MagicSkillMath.reduce(raw,rate,LIMIT)));
    }
}
