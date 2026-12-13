package io.github.heatwaveqc.tyr.progression.foundation;

/** The native selected school retains its equipment/base modifiers; choose only the
 * larger of general and selected school Tyr additive grants, never sum both. */
public final class GoetySchoolMath {
    private GoetySchoolMath(){}
    public static double selected(double nativeSchool,double generalTyr,double schoolTyr,boolean discount){
        if(!Double.isFinite(nativeSchool)||!Double.isFinite(generalTyr)||!Double.isFinite(schoolTyr))return nativeSchool;
        double extra=Math.max(0,Math.max(0,generalTyr)-Math.max(0,schoolTyr));
        if(extra<=0)return nativeSchool;
        // Do not worsen an existing native price, even if gear already achieves a greater discount.
        double ceiling=discount?.95:2048;
        if(nativeSchool>=ceiling)return nativeSchool;
        return Math.min(ceiling,nativeSchool+extra);
    }
}
