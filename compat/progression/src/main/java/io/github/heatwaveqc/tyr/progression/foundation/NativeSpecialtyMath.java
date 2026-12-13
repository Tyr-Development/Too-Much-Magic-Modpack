package io.github.heatwaveqc.tyr.progression.foundation;

/** Shared bounded arithmetic for scoped flat bonuses. No provider state. */
public final class NativeSpecialtyMath {
    private NativeSpecialtyMath(){}
    public static double speed(double base,double scale,double flat){
        if(!Double.isFinite(base)||!Double.isFinite(scale)||!Double.isFinite(flat))return base;
        // Never turn a zero-speed/unbreakable block into a harvestable block.
        if(base<=0)return base;
        return Math.min(100000,Math.max(0,base*scale+Math.max(0,flat)));
    }
    public static double pierce(double nativeValue,double bonus){
        if(!Double.isFinite(nativeValue)||!Double.isFinite(bonus)||bonus<=0)return nativeValue;
        // Preserve an existing value beyond the provider's ordinary range.
        return Math.max(nativeValue,Math.min(1000,nativeValue+bonus));
    }
}
