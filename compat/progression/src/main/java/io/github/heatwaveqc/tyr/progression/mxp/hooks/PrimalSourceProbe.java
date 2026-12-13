package io.github.heatwaveqc.tyr.progression.mxp.hooks;

/** Exact reflective 6.0.7 component shape; no Minecraft types in this probe. */
public final class PrimalSourceProbe {
    private PrimalSourceProbe(){}
    private static Object component(Object spell,String part){
        return MxpReflect.call(MxpReflect.call(spell,part),"getComponent");
    }
    public static Object source(Object spell,boolean requireActive){
        try{
            Object payload=component(spell,"payload");
            if(requireActive&&(!Boolean.TRUE.equals(MxpReflect.call(component(spell,"vehicle"),"isActive"))
                ||!Boolean.TRUE.equals(MxpReflect.call(payload,"isActive"))))return null;
            return MxpReflect.call(MxpReflect.call(payload,"getSource"),"getId");
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
}
