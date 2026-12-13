package io.github.heatwaveqc.tyr.progression.foundation;

/** Pure environmental arithmetic, independent of game and provider state. */
public final class EnvironmentalMath {
    private EnvironmentalMath(){}
    public static int daylight(int sky,int darken){
        return Math.max(0,Math.min(15,sky)-Math.max(0,darken));
    }
    public static double remainingMultiplier(double perRank,int rank){
        if(!Double.isFinite(perRank)||perRank<=0||rank<=0)return 1;
        return 1-Math.min(1,perRank*rank);
    }
}
