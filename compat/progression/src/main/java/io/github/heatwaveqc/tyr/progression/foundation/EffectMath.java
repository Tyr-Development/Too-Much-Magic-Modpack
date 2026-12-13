package io.github.heatwaveqc.tyr.progression.foundation;

/** Pure bounded mechanical calculations, with no schema/catalog dependency. */
public final class EffectMath {
    private EffectMath(){}
    /** A positive speed multiplier reduces a fixed timer, never below one tick. */
    public static int fasterTimer(int ticks,double rate){
        if(ticks<=0)return 0;
        return Math.max(1,(int)Math.ceil(ticks/(1+Math.min(4,Math.max(0,rate)))));
    }
    public static boolean crossesBelow(double before,double after,double threshold){return before>threshold&&after<=threshold;}
    public static int nextStreak(int prior,int cap,boolean sameSequence){return Math.min(cap,sameSequence?Math.max(0,prior)+1:1);}
    /** Apply a single bounded positive duration bonus; preserve infinite/invalid durations. */
    public static int increasedDuration(int ticks,double bonus){
        if(ticks<=1)return ticks;
        double multiplier=1+Math.min(0.95,Math.max(0,bonus));
        return (int)Math.min(Integer.MAX_VALUE,Math.ceil((double)ticks*multiplier));
    }
    public static int reducedDuration(int ticks,double fraction){
        if(ticks<=0)return ticks;
        return Math.max(1,(int)Math.ceil(ticks*(1-Math.min(0.95,Math.max(0,fraction)))));
    }
    public static double unbreakingPrefilter(int actual,int virtual,boolean armor){
        if(actual<0||virtual<=0)return 1;
        double before=armor?0.6+0.4/(actual+1.0):1.0/(actual+1.0);
        double after=armor?0.6+0.4/(actual+virtual+1.0):1.0/(actual+virtual+1.0);
        return Math.min(1,after/before);
    }
    public static double scaled(double amount,int rank,double cap){
        return Math.min(cap,Math.max(0,amount*Math.max(0,rank)));
    }
    public static double heal(double perRank,int rank,double basis,double cap){
        return Math.min(cap,scaled(perRank,rank,1)*Math.max(0,basis));
    }
}
