package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Optional;

/** Existing jump, landing and virtual Elytra propulsion settlement rules. */
public final class MovementPolicy {
    private MovementPolicy(){}
    public record Leap(double factor) {
        public static Leap decode(Definition.Effect effect){
            return new Leap(Math.max(1,Math.min(1.5,ParameterValues.legacyNumber(effect,"factor",1.2))));
        }
    }

    /** Compatibility accessor for old callers. */
    public static double legacyNumber(Definition.Effect effect,String key,double fallback){
        return ParameterValues.legacyNumber(effect,key,fallback);
    }

    /** Prior MechanicalSpec limits and weapon restriction for ranked bonuses. */
    public static double boundedBonus(Definition.Effect effect,double max){
        if(!effect.weapon().isEmpty())
            throw new IllegalArgumentException("Weapon selector not supported for "+effect.type());
        double n=effect.amountPerRank();
        if(!Double.isFinite(n)||n<0||n>max)throw new IllegalArgumentException("Invalid per_rank");
        return n;
    }

    public static final class Contributions {
        private double leap=1,jumpBonus,glideControl;
        private final java.util.ArrayList<Double> fallTerms=new java.util.ArrayList<>();
        private boolean leaping,glideAccess;
        public void leap(double factor){if(!leaping){leaping=true;leap=factor;}}
        public void jumpBonus(double perRank,int rank){jumpBonus+=perRank*rank;}
        public void fallReduction(double perRank,int rank){fallTerms.add(perRank*rank);}
        public void glideAccess(){glideAccess=true;}
        public void glideControl(double perRank,int rank){glideControl+=perRank*rank;}
        public boolean hasGlideAccess(){return glideAccess;}
        public double jumpFactor(){return Math.min(3,leap*(1+Math.max(0,jumpBonus)));}
        // Accumulate fall_reduction in source order after the base, matching legacy
        // arithmetic (base and individual reductions are exact except for doubles).
        public double fallReduction(){
            double total=leaping?3:0;
            for(double term:fallTerms)total+=term;
            return total;
        }
        public double glideControl(){return glideControl;}
        public float fallDistance(float distance){
            return (float)Math.max(0,distance-Math.min(128,fallReduction()));
        }
    }

    public record Vector(double x,double y,double z) {}
    public static boolean glideAllowed(boolean fallFlying,boolean entitled,boolean passenger,boolean water,boolean lava){
        return fallFlying&&entitled&&!passenger&&!water&&!lava;
    }

    /** No replacement of vanilla flight: return an optional gentle native velocity write. */
    public static Optional<Vector> glide(Vector velocity,Vector look,double control){
        double horizontalLook=Math.hypot(look.x(),look.z());
        double horizontalSpeed=Math.hypot(velocity.x(),velocity.z());
        double levelFactor=Math.max(0.0,1.0-Math.pow(Math.abs(look.y())/0.65,2));
        if(horizontalLook<0.2||levelFactor<=0.0)return Optional.empty();
        double forwardBoost=(0.016+Math.min(0.1,Math.max(0,control))*0.04)*levelFactor;
        double x=velocity.x(),z=velocity.z();
        if(horizontalSpeed<1.05){
            double step=Math.min(forwardBoost,1.05-horizontalSpeed);
            x+=look.x()/horizontalLook*step;
            z+=look.z()/horizontalLook*step;
        }
        double airspeedFactor=Math.min(1.0,Math.max(0.0,(horizontalSpeed-0.2)/0.35));
        double lift=0.026*levelFactor*airspeedFactor;
        double y=velocity.y();
        if(y<0.065)y=Math.min(0.065,y+lift);
        return Optional.of(new Vector(x,y,z));
    }
}
