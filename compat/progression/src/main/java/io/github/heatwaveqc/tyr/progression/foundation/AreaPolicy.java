package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import java.util.Set;

/** Typed area operations; target/operation budgets remain the scheduler's responsibility. */
public final class AreaPolicy {
    private AreaPolicy(){}
    private static double bounded(Definition.Effect e,double min,double max,boolean scoped){
        if(!e.weapon().isEmpty())throw new IllegalArgumentException("Weapon selector not supported for "+e.type());
        if(scoped&&(e.selector().isEmpty()||e.selector().equals("*")))throw new IllegalArgumentException("Effect requires explicit target");
        double n=e.amountPerRank();
        if(!Double.isFinite(n)||n<min||n>max)throw new IllegalArgumentException("Invalid per_rank");
        return n;
    }
    public record Schedule(int interval,int maxTargets){
        static Schedule decode(Map<String,String> p,int intervalDefault,int intervalMin,int targetDefault,int targetMax){
            return new Schedule(ParameterValues.integer(p,"interval_ticks",intervalDefault,intervalMin,200),
                ParameterValues.integer(p,"max_targets",targetDefault,1,targetMax));
        }
    }
    public record Magnet(String selector,double perRank,Schedule schedule,boolean moveXp){
        public static Magnet decode(Definition.Effect e){
            return new Magnet(e.selector(),bounded(e,.1,32,false),Schedule.decode(e.params(),5,5,16,32),
                ParameterValues.bool(e.params(),"move_xp",false));
        }
        public double radius(int rank){return EffectMath.scaled(perRank,rank,32);}
    }
    public enum Scope{SELF,HOSTILE,ALLIED,QUARRY}
    public record Pulse(String selector,double perRank,Schedule schedule,StatusPolicy status,Scope scope,boolean alliedPlayers){
        public static Pulse decode(Definition.Effect e){
            var p=e.params();String scope=p.getOrDefault("scope","self");
            if(!Set.of("self","hostile","allied","quarry").contains(scope))throw new IllegalArgumentException("Invalid pulse scope");
            var status=StatusPolicy.decode(p);
            if(scope.equals("quarry")&&!status.effect().equals("minecraft:glowing"))throw new IllegalArgumentException("Quarry pulse is highlighting only");
            return new Pulse(e.selector(),bounded(e,0,32,scope.equals("quarry")),Schedule.decode(p,20,10,8,32),
                status,Scope.valueOf(scope.toUpperCase(java.util.Locale.ROOT)),ParameterValues.bool(p,"allow_allied_players",false));
        }
        public double radius(int rank){return EffectMath.scaled(perRank,rank,32);}
    }
    public record Mark(String selector,double perRank,Schedule schedule,int duration,double minLook){
        public static Mark decode(Definition.Effect e){
            var p=e.params();
            // max_targets was previously validated only when the operation ran.
            return new Mark(e.selector(),bounded(e,0,32,true),Schedule.decode(p,20,10,8,32),
                ParameterValues.integer(p,"duration_ticks",80,1,1200),ParameterValues.number(p,"min_look_cosine",.985,.5,1));
        }
        public double radius(int rank){return EffectMath.scaled(perRank,rank,32);}
        public boolean aimed(double distanceSquared,double nearest,double cosine){
            return distanceSquared>.01&&distanceSquared<nearest&&cosine>=minLook;
        }
    }
    public record Motion(String selector,double perRank,Schedule schedule,double radius,double minFall,ProcPolicy proc){
        public static Motion decode(Definition.Effect e){
            var p=e.params();
            return new Motion(e.selector(),bounded(e,0,2,true),Schedule.decode(p,20,10,8,16),
                ParameterValues.number(p,"radius",4,.5,16),ParameterValues.number(p,"min_fall_distance",3,1,64),ProcPolicy.decode(p));
        }
        public double force(int rank){return EffectMath.scaled(perRank,rank,2);}
        public boolean landingEligible(float distance){return distance>=minFall;}
        public double strength(double distance,int rank,boolean pull){
            return Math.min(force(rank),pull?Math.max(0,distance-1):force(rank));
        }
    }
}
