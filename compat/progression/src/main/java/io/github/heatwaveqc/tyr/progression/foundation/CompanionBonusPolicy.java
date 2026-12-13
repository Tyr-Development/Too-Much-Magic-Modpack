package io.github.heatwaveqc.tyr.progression.foundation;

/** Opt-in native scope and noncompounding base attack arithmetic. */
public final class CompanionBonusPolicy {
    private CompanionBonusPolicy(){}
    public static boolean scope(String ownership,boolean nativeOwned){
        return "native_or_progression".equals(ownership)||(!nativeOwned&&"progression".equals(ownership));
    }
    public static double damage(double hit,double base,double hitRate,double baseRate){
        if(!Double.isFinite(hit)||hit<=0)return hit;
        double h=Double.isFinite(hitRate)?Math.min(2,Math.max(0,hitRate)):0;
        double b=Double.isFinite(baseRate)?Math.min(2,Math.max(0,baseRate)):0;
        double nativeBase=Double.isFinite(base)?Math.max(0,base):0;
        return Math.min(1000000,hit*(1+h)+nativeBase*b);
    }
}
