package io.github.heatwaveqc.tyr.progression.mxp.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.ArrayList;

/** Pure final-paying-unit policy for the immutable native quote. No debit or player mutation. */
public final class AnsThriftMath {
    public static final String MARKER="tmm_thrift";
    private AnsThriftMath(){}

    public static double factor(double fraction){
        if(!Double.isFinite(fraction)||fraction<=0)return 1;
        return BigDecimal.ONE.subtract(BigDecimal.valueOf(Math.min(.95,fraction))).doubleValue();
    }

    /** ANS only owns the two native spell systems. Until matched admission and debit
     * are proven, unmanaged native Ars under ANS remains undiscounted as before. */
    public static boolean nativeQuoteHeld(String source,boolean ansLoaded){
        return ansLoaded&&("ars_nouveau:spell".equals(source)||"irons_spellbooks:spell".equals(source));
    }

    public record Leg(String unit,double amount){}
    public record Movement(double before,double requested,double after,double reported,boolean clean){}
    /** Mirror ANS 3.3.5 ResourceAccess.acceptsDebit and BridgeResourceAccess subtraction.
     * Iron is float-backed; the native actual debit need not equal the nominal integer quote. */
    public static double settledMana(List<Leg> quote,List<Leg> paid,List<Movement> moves){
        if(quote==null||moves==null||quote.size()!=moves.size())return 0;
        var expected=new ArrayList<Leg>();
        for(int i=0;i<quote.size();i++){
            Leg leg=quote.get(i);Movement move=moves.get(i);
            if(leg==null||!mana(leg.unit())||!Double.isFinite(leg.amount())||leg.amount()<0||
                move==null||!move.clean()||!Double.isFinite(move.before())||!Double.isFinite(move.after())||
                !Double.isFinite(move.reported())||move.reported()<0||move.before()<leg.amount()||
                move.requested()!=leg.amount())return 0;
            double after="IRONS_MANA".equals(leg.unit())?
                (double)((float)move.before()-(float)leg.amount()):move.before()-leg.amount();
            double debit=move.before()-move.after();
            if(move.after()!=after||debit<0||(leg.amount()>0&&(debit<=0||move.reported()<=0)))return 0;
            expected.add(new Leg(leg.unit(),debit));
        }
        var measured=totals(expected);
        var actual=totals(paid);
        if(measured==null||actual==null||!measured.equals(actual))return 0;
        double total=actual.values().stream().mapToDouble(Double::doubleValue).sum();
        return Double.isFinite(total)?total:0;
    }
    private static java.util.Map<String,Double> totals(List<Leg> legs){
        if(legs==null)return null;
        var totals=new java.util.HashMap<String,Double>();
        for(var leg:legs){
            if(leg==null||!Double.isFinite(leg.amount())||leg.amount()<0||leg.amount()>Integer.MAX_VALUE)return null;
            if(leg.amount()==0)continue;
            if(!mana(leg.unit()))return null;
            double sum=totals.merge(leg.unit(),leg.amount(),Double::sum);
            if(!Double.isFinite(sum)||sum>Integer.MAX_VALUE)return null;
        }
        return totals;
    }
    public static boolean validFactor(double f){return Double.isFinite(f)&&f>=.05&&f<=1;}
    public static boolean mana(String unit){return "ARS_MANA".equals(unit)||"IRONS_MANA".equals(unit);}

    /**
     * Empty, malformed, non-mana or already non-integral native legs are not transformed.
     * A zero stays zero. Every formerly positive rounded leg stays >=1 and <= its native cost.
     */
    public static List<Leg> discount(List<Leg> legs,double factor){
        if(legs==null||legs.isEmpty()||!validFactor(factor))return null;
        var out=new ArrayList<Leg>(legs.size());
        for(var leg:legs){
            if(leg==null||!mana(leg.unit())||!Double.isFinite(leg.amount())||
                leg.amount()<0||leg.amount()>Integer.MAX_VALUE||leg.amount()!=Math.rint(leg.amount()))return null;
            double amount=leg.amount();
            if(amount>0&&factor<1){
                // Decimal product avoids ceil(20 * (1 - .95)) becoming 2 through floating error.
                amount=Math.max(1,BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(factor))
                    .setScale(0,RoundingMode.CEILING).doubleValue());
                amount=Math.min(leg.amount(),amount);
            }
            out.add(new Leg(leg.unit(),amount));
        }
        return List.copyOf(out);
    }
}
