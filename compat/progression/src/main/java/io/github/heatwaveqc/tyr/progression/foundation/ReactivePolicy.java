package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Set;

/** Reload-compiled configurations for the native post-damage and kill phases. */
public final class ReactivePolicy {
    private ReactivePolicy(){}
    private static double bounded(Definition.Effect e,double max,boolean weapon){
        if(!weapon&&!e.weapon().isEmpty())throw new IllegalArgumentException("Weapon selector not supported for "+e.type());
        double a=e.amountPerRank();
        if(!Double.isFinite(a)||a<0||a>max)throw new IllegalArgumentException("Invalid per_rank");
        return a;
    }
    public record Status(double perRank,StatusPolicy status,ProcPolicy proc){
        public static Status hit(Definition.Effect e){return decode(e,true);}
        static Status decode(Definition.Effect e,boolean weapon){
            return new Status(bounded(e,1,weapon),StatusPolicy.decode(e.params()),ProcPolicy.decode(e.params()));
        }
        public double chance(int rank){return EffectMath.scaled(perRank,rank,1)*proc.chance();}
    }
    public record Hurt(Status status,boolean self){
        public static Hurt decode(Definition.Effect e){
            String recipient=e.params().getOrDefault("recipient","self");
            if(!Set.of("self","attacker").contains(recipient))throw new IllegalArgumentException("Invalid reactive status recipient");
            return new Hurt(Status.decode(e,false),recipient.equals("self"));
        }
    }
    public record Threshold(Status status,double threshold){
        public static Threshold decode(Definition.Effect e){
            return new Threshold(Status.decode(e,false),ParameterValues.number(e.params(),"threshold",.3,.01,.99));
        }
        public boolean crossed(double health,double maxHealth,float damage){
            double max=Math.max(1,maxHealth),after=health/max,before=Math.min(1,after+damage/max);
            return EffectMath.crossesBelow(before,after,threshold);
        }
    }
    public enum Basis { FLAT,TARGET_HEALTH,DAMAGE }
    public record Heal(double perRank,ProcPolicy proc,Basis basis,double maxHeal){
        public static Heal decode(Definition.Effect e,boolean kill){
            String value=e.params().getOrDefault("basis",kill?"target_health":"damage");
            Basis basis=switch(value){
                case "flat"->Basis.FLAT;
                case "target_health"->Basis.TARGET_HEALTH;
                case "damage"->Basis.DAMAGE;
                default->throw new IllegalArgumentException("Invalid healing basis");
            };
            if(kill&&basis==Basis.DAMAGE)throw new IllegalArgumentException("Kill event has no final damage amount");
            return new Heal(bounded(e,basis==Basis.FLAT?100:1,true),ProcPolicy.decode(e.params()),basis,
                ParameterValues.number(e.params(),"max_heal",20,.01,100));
        }
        public double healing(int rank,double targetMax,float damage){
            return basis==Basis.FLAT?EffectMath.scaled(perRank,rank,maxHeal):
                EffectMath.heal(perRank,rank,basis==Basis.DAMAGE?damage:targetMax,maxHeal);
        }
    }
    public record Counter(double perRank,ProcPolicy proc,double maxDamage){
        public static Counter decode(Definition.Effect e){
            // Preserve the historical distinction: omission validates with 40,
            // but legacy roll() actually used the common cooldown default of zero.
            ParameterValues.integer(e.params(),"cooldown_ticks",40,1,72000);
            return new Counter(bounded(e,20,false),ProcPolicy.decode(e.params()),ParameterValues.number(e.params(),"max_damage",20,.01,100));
        }
        public float damage(int rank){return (float)EffectMath.scaled(perRank,rank,maxDamage);}
    }
}
