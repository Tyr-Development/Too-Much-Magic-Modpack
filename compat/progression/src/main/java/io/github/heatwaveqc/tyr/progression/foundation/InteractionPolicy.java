package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Existing bow/crossbow charge and animal interaction policies. */
public final class InteractionPolicy {
    private InteractionPolicy(){}
    public record FastHands(String weapon,double perRank){
        public static FastHands decode(Definition.Effect e){
            double n=e.amountPerRank();
            if(e.weapon().isEmpty()||!Double.isFinite(n)||n<0||n>2)
                throw new IllegalArgumentException("Fast Hands requires a weapon ID/tag and bounded speed bonus");
            return new FastHands(e.weapon(),n);
        }
        public double contribution(int rank){return perRank*rank;}
    }
    public static final class BowSettlement{
        private double bonus;
        public void contribute(double amount){bonus+=amount;}
        public int extraTicks(int playerTick){
            double bounded=Math.min(2,Math.max(0,bonus));
            int whole=(int)Math.floor(bounded);
            return whole+(playerTick%20<Math.round((bounded-whole)*20)?1:0);
        }
        public int duration(int playerTick,int remaining){
            int extra=extraTicks(playerTick);
            return extra>0?Math.max(1,remaining-extra):remaining;
        }
    }
    public record Friendship(String selector){
        public static Friendship decode(Definition.Effect e){return new Friendship(e.selector());}
    }
    public record AnimalAction(boolean calm,boolean breed){
        public boolean eligible(){return calm||breed;}
    }
}
