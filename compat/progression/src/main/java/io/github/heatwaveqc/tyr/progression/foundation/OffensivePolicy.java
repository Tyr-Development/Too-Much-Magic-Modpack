package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import java.util.Set;

/** The four former offensive branches, with historical validation and math. */
public final class OffensivePolicy {
    private OffensivePolicy(){}
    private static double bounded(Definition.Effect e,double max){
        double a=e.amountPerRank();
        if(!Double.isFinite(a)||a<0||a>max)throw new IllegalArgumentException("Invalid per_rank");
        return a;
    }
    private static void delivery(Map<String,String> p){
        if(!Set.of("melee","projectile","any").contains(p.getOrDefault("delivery","any")))
            throw new IllegalArgumentException("Invalid delivery");
    }
    public record Critical(double perRank,ProcPolicy proc,double multiplier){
        public static Critical decode(Definition.Effect e){
            return new Critical(bounded(e,1),ProcPolicy.decode(e.params()),ParameterValues.number(e.params(),"multiplier",2,1,5));
        }
        public double chance(int rank){return EffectMath.scaled(perRank,rank,1)*proc.chance();}
    }
    public record LowHealth(double perRank,double threshold){
        public static LowHealth decode(Definition.Effect e){
            delivery(e.params());
            return new LowHealth(bounded(e,5),ParameterValues.number(e.params(),"threshold",.3,.01,1));
        }
        public double multiplier(double fraction,int rank){return fraction<=threshold?1+EffectMath.scaled(perRank,rank,5):1;}
    }
    public record Backstab(double perRank,double minRear){
        public static Backstab decode(Definition.Effect e){
            // The old backstab schema did not validate delivery; retain that behavior.
            return new Backstab(bounded(e,2),ParameterValues.number(e.params(),"min_rear_cosine",.5,0,1));
        }
        public double multiplier(boolean direct,double dx,double dz,double lookX,double lookZ,int rank){
            double len=Math.hypot(dx,dz),facing=Math.hypot(lookX,lookZ);
            boolean rear=len>1e-6&&facing>1e-6&&(dx*lookX+dz*lookZ)/(len*facing)<=-minRear;
            return direct&&rear?1+EffectMath.scaled(perRank,rank,2):1;
        }
    }
    public record HitStreak(double perRank,int maxStacks,int expiry,boolean sameTarget){
        public static HitStreak decode(Definition.Effect e){
            var p=e.params();
            if(e.selector().isEmpty()||e.selector().equals("*"))throw new IllegalArgumentException("Effect requires explicit target");
            delivery(p);
            return new HitStreak(bounded(e,2),ParameterValues.integer(p,"max_stacks",5,1,20),
                ParameterValues.integer(p,"expiry_ticks",100,1,1200),ParameterValues.bool(p,"same_target",true));
        }
        public double multiplier(int rank,int count){return 1+Math.min(5,EffectMath.scaled(perRank,rank,2)*count);}
    }
    /** Multiplication is in original configured order; one event-local write at most. */
    public static final class DamageSettlement {
        private double multiplier=1;
        public void contribute(double factor){multiplier*=factor;}
        public boolean changes(){return multiplier!=1;}
        public float amount(float incoming){return changes()?(float)Math.min(1000000,incoming*Math.min(10,multiplier)):incoming;}
    }
}
