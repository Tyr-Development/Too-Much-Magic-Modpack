package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Map;
import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Pure parameter decoding. Strict and historically tolerant parsing stay distinct. */
public final class ParameterValues {
    private ParameterValues(){}
    public static double number(Map<String,String> p,String key,double fallback,double min,double max){
        double n=Double.parseDouble(p.getOrDefault(key,Double.toString(fallback)));
        if(!Double.isFinite(n)||n<min||n>max)throw new IllegalArgumentException("Invalid "+key);
        return n;
    }
    public static int integer(Map<String,String> p,String key,int fallback,int min,int max){
        int n=Integer.parseInt(p.getOrDefault(key,Integer.toString(fallback)));
        if(n<min||n>max)throw new IllegalArgumentException("Invalid "+key);return n;
    }
    public static boolean bool(Map<String,String> p,String key,boolean fallback){
        String s=p.getOrDefault(key,Boolean.toString(fallback));
        if(!s.equals("true")&&!s.equals("false"))throw new IllegalArgumentException("Invalid "+key);
        return Boolean.parseBoolean(s);
    }
    // Historical parameters tolerated malformed numbers with a fallback and clamped
    // numeric values, not a newly stricter schema.
    public static double legacyNumber(Definition.Effect effect,String key,double fallback){
        try{return Double.parseDouble(effect.params().getOrDefault(key,Double.toString(fallback)));}
        catch(NumberFormatException ignored){return fallback;}
    }

}
