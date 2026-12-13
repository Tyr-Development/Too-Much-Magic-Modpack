package io.github.heatwaveqc.tyr.progression.foundation;

/** Legacy surface buoyancy rule; no new fluid or movement semantics. */
public final class WaterWalkingPolicy {
    private WaterWalkingPolicy(){}
    public static boolean allowed(boolean crouching,boolean passenger,boolean submerged,boolean flying){
        return !crouching&&!passenger&&!submerged&&!flying;
    }
    public static boolean lift(double vertical){return vertical<0.08;}
    public static final double MIN_VERTICAL=0.08;
}
