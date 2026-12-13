package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Set;

/** Pure policies for the existing gear durability and basic harvest effects. */
public final class EquipmentPolicy {
    private EquipmentPolicy(){}
    public enum Slot { MAINHAND,OFFHAND,HEAD,CHEST,LEGS,FEET,ARMOR,ALL }
    public record Durability(String selector,Slot slot,boolean repair,int interval,double perRank){
        public static Durability decode(Definition.Effect e){
            var p=e.params();
            String slot=p.getOrDefault("slot","mainhand"),action=p.getOrDefault("action","repair");
            double n=e.amountPerRank();
            if(!Set.of("mainhand","offhand","head","chest","legs","feet","armor","all").contains(slot)||
                !Set.of("repair","damage").contains(action)||!Double.isFinite(n)||n<0||n>64)
                throw new IllegalArgumentException("Unsafe gear durability effect");
            return new Durability(e.selector(),Slot.valueOf(slot.toUpperCase(java.util.Locale.ROOT)),action.equals("repair"),
                ParameterValues.integer(p,"interval_ticks",20,1,72000),n);
        }
        public int amount(int tick,int rank){
            return tick%interval==0?(int)Math.min(64,Math.floor(perRank*rank)):0;
        }
        public int repairedDamage(int damage,int amount){return Math.max(0,damage-amount);}
    }
    public record MiningSpeed(String selector,double perRank){
        public static MiningSpeed decode(Definition.Effect e){return new MiningSpeed(e.selector(),e.amountPerRank());}
        public double contribution(int rank){return perRank*rank;}
    }
    public record HarvestTier(String selector,int tier){
        public static HarvestTier decode(Definition.Effect e){return new HarvestTier(e.selector(),e.tier());}
        public boolean permits(int rank,int required){return Math.min(tier,rank)>=required&&required>=0;}
    }
    public static final class MiningSettlement {
        private double scale=1;
        public void contribute(double bonus){scale+=bonus;}
        public boolean changes(){return scale!=1;}
        public float speed(float original){return changes()?(float)Math.min(100000,Math.max(0,original*scale)):original;}
    }
}
