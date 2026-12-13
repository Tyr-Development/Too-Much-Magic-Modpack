package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Reload-compiled defensive and regeneration configurations. */
public final class DefensivePolicy {
    private DefensivePolicy(){}
    private static double validate(Definition.Effect fx,double max,boolean scoped){
        if(!fx.weapon().isEmpty())throw new IllegalArgumentException("Weapon selector not supported for "+fx.type());
        if(scoped&&(fx.selector().isEmpty()||fx.selector().equals("*")))throw new IllegalArgumentException("Effect requires explicit target");
        double n=fx.amountPerRank();
        if(!Double.isFinite(n)||n<0||n>max)throw new IllegalArgumentException("Invalid per_rank");
        return n;
    }
    public record Deflection(String selector,double perRank,ProcPolicy proc,double minFront){
        public static Deflection decode(Definition.Effect fx){
            return new Deflection(fx.selector(),validate(fx,1,false),ProcPolicy.decode(fx.params()),
                ParameterValues.number(fx.params(),"min_front_cosine",.5,0,1));
        }
        public double chance(int rank){return EffectMath.scaled(perRank,rank,1)*proc.chance();}
    }
    public record Reflection(String selector,String damageTag,double perRank,ProcPolicy proc,double fraction,double maxDamage){
        public static Reflection decode(Definition.Effect fx){
            return new Reflection(fx.selector(),fx.damageTag(),validate(fx,1,true),ProcPolicy.decode(fx.params()),
                ParameterValues.number(fx.params(),"reflect_fraction",1,0,1),ParameterValues.number(fx.params(),"max_damage",20,.01,100));
        }
        public double chance(int rank){return EffectMath.scaled(perRank,rank,.75)*proc.chance();}
        public float damage(float incoming){return (float)Math.min(maxDamage,incoming*fraction);}
    }
    public record Regeneration(double perRank,int interval,int afterDamage){
        public static Regeneration decode(Definition.Effect fx){
            return new Regeneration(validate(fx,20,false),ParameterValues.integer(fx.params(),"interval_ticks",20,20,200),
                ParameterValues.integer(fx.params(),"after_damage_ticks",80,0,72000));
        }
        public double healing(int tick,long now,long hurt,int rank){
            return tick%(((interval+4)/5)*5)==0&&(hurt<0||hurt>now||now-hurt>=afterDamage)
                ?EffectMath.scaled(perRank,rank,20):0;
        }
    }
}
