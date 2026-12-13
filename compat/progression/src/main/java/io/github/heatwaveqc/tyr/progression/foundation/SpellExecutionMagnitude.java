package io.github.heatwaveqc.tyr.progression.foundation;

/** A synchronous native effect's magnitude snapshot. Unlike the one-use
 * carrier claim, the exact effect may read its factor for multiple independent
 * base components (e.g. minimum and maximum damage). No ambient actor lookup. */
public final class SpellExecutionMagnitude {
    private SpellExecutionMagnitude(){}
    private record Frame(Object action,Object actor,Object world,Object tool,float factor){}
    private static final ThreadLocal<Frame> ACTIVE=new ThreadLocal<>();

    public static void run(Object action,Object actor,Object world,Object tool,float factor,Runnable effect){
        Frame previous=ACTIVE.get();
        ACTIVE.set(new Frame(action,actor,world,tool,SpellMagnitudeScope.valid(factor)?factor:1f));
        try{
            effect.run();
        }finally{
            if(previous==null)ACTIVE.remove();else ACTIVE.set(previous);
        }
    }

    public static float factor(Object action,Object actor,Object world,Object tool){
        Frame f=ACTIVE.get();
        return f!=null&&action!=null&&actor!=null&&world!=null&&tool!=null&&
            f.action()==action&&f.actor()==actor&&f.world()==world&&f.tool()==tool?f.factor():1f;
    }

    public static float scale(Object action,Object actor,Object world,Object tool,float base){
        return SpellMagnitudeScope.scale(base,factor(action,actor,world,tool));
    }
}
