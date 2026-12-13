package io.github.heatwaveqc.tyr.progression.foundation;

/** Independent affinity and retaliation policy. Native AI is the default. */
public final class CreatureAffinityPolicy {
    private CreatureAffinityPolicy(){}
    public static final long RETALIATION_TICKS=600;
    public static final int MAX_AGGRESSORS=64;
    public static boolean fresh(long now,long until){
        return now>=0&&until>now&&until-now<=RETALIATION_TICKS;
    }
    public static boolean suppress(boolean eligible,boolean exempt,boolean provoked){
        return eligible&&!exempt&&!provoked;
    }
}
