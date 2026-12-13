package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Typed legacy detection modifier, with one event-local range settlement. */
public record DetectionPolicy(String selector,double perRank,double reference,boolean nativeRange,boolean sneakOnly){
    public static DetectionPolicy decode(Definition.Effect fx){
        if(!fx.weapon().isEmpty())throw new IllegalArgumentException("Weapon selector not supported for "+fx.type());
        if(fx.selector().isEmpty()||fx.selector().equals("*"))throw new IllegalArgumentException("Effect requires explicit target");
        double amount=fx.amountPerRank();
        if(!Double.isFinite(amount)||amount<0||amount>.95)throw new IllegalArgumentException("Invalid per_rank");
        var p=fx.params();
        return new DetectionPolicy(fx.selector(),amount,MechanicalSpec.number(p,"reference_range",16,1,64),
            MechanicalSpec.bool(p,"native_range",false),MechanicalSpec.bool(p,"sneak_only",false));
    }
    public static final class Contributions{
        private double detection=1,reference=0,nativeDetection=1;
        private boolean nativeRange;
        public void add(DetectionPolicy p,int rank){
            double remaining=1-MechanicalSpec.scaled(p.perRank(),rank,.95);
            if(p.nativeRange()){nativeDetection*=remaining;nativeRange=true;}
            else{detection*=remaining;reference=Math.max(reference,p.reference());}
        }
        public boolean usesNativeRange(){return nativeRange;}
        public double limit(double follow){
            double limit=reference>0?Math.max(2,reference*Math.max(.05,detection)):Double.POSITIVE_INFINITY;
            if(nativeRange&&Double.isFinite(follow)&&follow>0)
                limit=Math.min(limit,Math.max(2,follow*Math.max(.05,nativeDetection)));
            return limit;
        }
    }
}
