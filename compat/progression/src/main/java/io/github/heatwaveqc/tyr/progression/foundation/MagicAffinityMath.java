package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;
import java.util.HashMap;

/** Signed, per-effect affinity contribution, independent of provider and Path. */
public final class MagicAffinityMath {
    private MagicAffinityMath(){}
    public enum Match { UNKNOWN, FAVORABLE, OPPOSED, NEUTRAL, CONFLICT }
    public static Match classify(Set<String> tags,Set<String> favorable,Set<String> opposed){
        if(tags==null||tags.isEmpty())return Match.UNKNOWN;
        boolean good=tags.stream().anyMatch(favorable::contains),bad=tags.stream().anyMatch(opposed::contains);
        if(good&&bad)return Match.CONFLICT;
        if(good)return Match.FAVORABLE;
        if(bad)return Match.OPPOSED;
        return Match.NEUTRAL;
    }
    public static double contribution(Match match,double favored,double opposed,double neutral){
        return switch(match){
            case FAVORABLE->favored;
            case OPPOSED->opposed;
            case NEUTRAL->neutral;
            case UNKNOWN,CONFLICT->0;
        };
    }
    /** An empty group means ordinary signed addition. Each named positive-only
     * group contributes its highest matching invested magnitude, never its sum. */
    public record Contribution(String maximumGroup,double amount){}
    public static double combine(Iterable<Contribution> contributions){
        double sum=0;
        var maxima=new HashMap<String,Double>();
        for(var contribution:contributions){
            double amount=contribution.amount();
            if(!Double.isFinite(amount))return Double.NaN;
            String group=contribution.maximumGroup();
            if(group==null||group.isEmpty())sum+=amount;
            else {
                if(amount<0)return Double.NaN;
                maxima.merge(group,amount,Math::max);
            }
        }
        for(double amount:maxima.values())sum+=amount;
        return sum;
    }
    /** Apply exactly once to native positive magnitude, after native stats/gear.
     * Multiple eligible configured rank effects add; unknown/conflict has no grant.
     * Never turn healing or damage negative, or create an effect from zero. */
    public static double apply(double nativeValue,double signedContribution){
        if(!Double.isFinite(nativeValue)||nativeValue<=0||!Double.isFinite(signedContribution))return nativeValue;
        double factor=1+Math.max(-0.95,Math.min(4,signedContribution));
        double value=nativeValue*factor;
        return Double.isFinite(value)?value:nativeValue;
    }
}
