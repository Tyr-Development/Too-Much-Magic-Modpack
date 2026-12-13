package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.core.DamageMultiplierPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Typed core damage contributions; exact legacy arithmetic and schema. */
public final class CoreDamagePolicy {
    private CoreDamagePolicy(){}
    public record Melee(double perRank){
        public static Melee decode(Definition.Effect e){return new Melee(e.amountPerRank());}
        public double amount(int rank){return perRank*rank;}
    }
    public enum Delivery{MELEE,ARROW,ANY}
    public record SourceDamage(double perRank,Delivery delivery){
        public static SourceDamage decode(Definition.Effect e){
            var delivery=switch(e.params().getOrDefault("delivery","melee")){
                case "melee"->Delivery.MELEE;
                case "arrow"->Delivery.ARROW;
                case "any"->Delivery.ANY;
                default->throw new IllegalArgumentException("Damage delivery must be melee, arrow or any");
            };
            return new SourceDamage(e.amountPerRank(),delivery);
        }
        public boolean allows(boolean melee,boolean arrow,boolean special){
            return special||melee&&(delivery==Delivery.MELEE||delivery==Delivery.ANY)||
                arrow&&(delivery==Delivery.ARROW||delivery==Delivery.ANY);
        }
        public double amount(int rank){return perRank*rank;}
    }
    public record Resistance(String selector,String damageTag,double perRank){
        public static Resistance decode(Definition.Effect e){
            double n=e.amountPerRank();
            if(!Double.isFinite(n)||n<0||n>1)throw new IllegalArgumentException("Damage reduction must be in [0,1]");
            return new Resistance(e.selector(),e.damageTag(),n);
        }
        public double factor(int rank){return DamageMultiplierPolicy.factor(perRank,rank);}
    }
    public record Evasion(String selector,double perRank){
        public static Evasion decode(Definition.Effect e){
            double n=e.amountPerRank();
            if(!e.selector().startsWith("#")||!Double.isFinite(n)||n<0||n>.75)
                throw new IllegalArgumentException("Evasion requires a quarry entity tag and a chance in [0,0.75]");
            return new Evasion(e.selector(),n);
        }
        public double chance(int rank){return perRank*rank;}
    }
    public record Direct(double perRank){
        public static Direct decode(Definition.Effect e){
            double n=e.amountPerRank();
            if(!e.weapon().isEmpty())throw new IllegalArgumentException("Weapon selector not supported for "+e.type());
            if(!Double.isFinite(n)||n<0||n>.75)throw new IllegalArgumentException("Invalid per_rank");
            return new Direct(n);
        }
        public double chance(int rank,boolean eligible){return eligible?perRank*rank:0;}
    }
    /** Shared melee sum differs intentionally from sequential positive source bonus writes. */
    public static final class MeleeSettlement{
        private double sum;
        public void contribute(double amount){sum+=amount;}
        public boolean changes(){return sum>0;}
        public float amount(float incoming){return changes()?(float)Math.min(1000000,incoming+sum):incoming;}
    }
    public static float addSource(float incoming,double contribution){
        return contribution>0?(float)Math.min(1000000,incoming+contribution):incoming;
    }
    public static final class DodgeSettlement{
        private double chance;
        public void contribute(double contribution){chance=Math.min(.75,chance+contribution);}
        public double chance(){return chance;}
        public boolean rolls(){return chance>0;}
        public boolean succeeds(double sample){return rolls()&&sample<chance;}
    }
    public static final class ResistanceSettlement{
        private double factor=1;
        public void contribute(double contribution){factor*=contribution;}
        public boolean immune(){return DamageMultiplierPolicy.immune(factor);}
        public boolean changes(){return factor!=1;}
        public float amount(float incoming){return changes()?(float)Math.max(0,incoming*factor):incoming;}
    }
}
