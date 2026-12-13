package io.github.heatwaveqc.tyr.progression.foundation;

/** Bounded discrete ballistic approximation, before fluid drag/collisions. */
public final class SurfaceLeapMath {
    private SurfaceLeapMath(){}
    public static final double MAX_DEPTH=.35;
    public static final double MAX_HEIGHT=16;
    public static final double MAX_SPEED=3.0;
    public static boolean nearSurface(double depth){
        return Double.isFinite(depth)&&depth>=0&&depth<=MAX_DEPTH;
    }
    public static double apex(double speed,double gravity){
        if(!Double.isFinite(speed)||!Double.isFinite(gravity)||speed<0||speed>MAX_SPEED
            ||gravity<.02||gravity>.2)return Double.NaN;
        double y=0,v=speed;
        for(int i=0;i<160&&v>0;i++){
            y+=v;
            v=(v-gravity)*.98;
        }
        return y;
    }
    public static double launch(double height,double depth,double gravity){
        if(!Double.isFinite(height)||height<=0||height>MAX_HEIGHT||!nearSurface(depth)
            ||!Double.isFinite(gravity)||gravity<.02||gravity>.2)return 0;
        double target=height+depth;
        if(apex(MAX_SPEED,gravity)<target)return 0;
        double lo=0,hi=MAX_SPEED;
        for(int i=0;i<32;i++){
            double mid=(lo+hi)*.5;
            if(apex(mid,gravity)<target)lo=mid;else hi=mid;
        }
        return hi;
    }
}
