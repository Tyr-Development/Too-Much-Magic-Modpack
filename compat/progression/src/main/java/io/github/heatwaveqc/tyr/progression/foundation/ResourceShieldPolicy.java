package io.github.heatwaveqc.tyr.progression.foundation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.*;

/** Pure personal-resource shield arithmetic. Native providers and XP settlement
 * remain server owned. One first-access pool = 100 normalized shield units. */
public final class ResourceShieldPolicy {
    private ResourceShieldPolicy() {}
    private static final BigDecimal HUNDRED=BigDecimal.valueOf(100);
    private static final BigDecimal THOUSAND=BigDecimal.valueOf(1000);
    private static final MathContext MC=MathContext.DECIMAL128;
    public record Pool(String provider, String identity, Set<String> capacityBindings,
                       boolean personal, double maximum, double reference, String priorityProvider) {
        public Pool(String provider,String identity,Set<String> capacityBindings,boolean personal,double maximum,double reference){
            this(provider,identity,capacityBindings,personal,maximum,reference,provider);
        }
        public Pool { capacityBindings=Set.copyOf(capacityBindings); }
        public boolean valid() {
            return personal && provider!=null && !provider.isBlank() && identity!=null && !identity.isBlank()
                && priorityProvider!=null&&!priorityProvider.isBlank() && positive(maximum) && positive(reference) && Double.isFinite(normalized(maximum,reference));
        }
    }
    /** Compare exact decimal ratios rather than introducing artificial float ties.
     * Aliases with inconsistent effective normalized capacities fail closed. */
    public static Optional<Pool> select(Collection<Pool> pools, Set<String> bindings, List<String> priority) {
        if(bindings.isEmpty())return Optional.empty();
        var canonical=new HashMap<String,Pool>();
        for(var pool:pools){
            if(!pool.valid()||Collections.disjoint(pool.capacityBindings(),bindings))continue;
            var old=canonical.get(pool.identity());
            if(old!=null&&compareCapacity(old,pool)!=0)return Optional.empty();
            if(old==null||comparePriority(pool,old,priority)<0)canonical.put(pool.identity(),pool);
        }
        return canonical.values().stream().min((a,b)->{
            int c=compareCapacity(b,a);
            return c!=0?c:comparePriority(a,b,priority);
        });
    }
    private static int compareCapacity(Pool a,Pool b) {
        return decimal(a.maximum()).multiply(decimal(b.reference()))
            .compareTo(decimal(b.maximum()).multiply(decimal(a.reference())));
    }
    private static int comparePriority(Pool a,Pool b,List<String> priority) {
        int ai=priority.indexOf(a.priorityProvider()),bi=priority.indexOf(b.priorityProvider());
        int c=Integer.compare(ai<0?Integer.MAX_VALUE:ai,bi<0?Integer.MAX_VALUE:bi);
        if(c!=0)return c;
        c=a.priorityProvider().compareTo(b.priorityProvider());
        if(c!=0)return c;
        c=a.provider().compareTo(b.provider());
        return c!=0?c:a.identity().compareTo(b.identity());
    }
    private static BigDecimal decimal(double x){return BigDecimal.valueOf(x);}
    private static boolean positive(double x){return Double.isFinite(x)&&x>0;}
    private static boolean nonnegative(double x){return Double.isFinite(x)&&x>=0;}
    public static double normalized(double nativeAmount,double reference) {
        if(!nonnegative(nativeAmount)||!positive(reference))return Double.NaN;
        return decimal(nativeAmount).multiply(HUNDRED).divide(decimal(reference),MC).doubleValue();
    }
    public static double capacity(Pool pool,double fraction) {
        if(pool==null||!pool.valid()||!nonnegative(fraction)||fraction>1)return 0;
        return normalized(pool.maximum(),pool.reference())*fraction;
    }
    public static double clamp(double charge,double cap) {
        if(!nonnegative(charge)||!nonnegative(cap))return 0;
        return Math.min(charge,cap);
    }
    public record Damage(double charge,double remaining,double absorbed){}
    public static Damage damage(double charge,double cap,double damage) {
        double available=clamp(charge,cap);
        if(!positive(damage))return new Damage(available,damage,0);
        double absorbed=Math.min(available,damage);
        return new Damage(available-absorbed,damage-absorbed,absorbed);
    }
    public record Request(double nativeAmount,double carry){}
    /** The carry is only fractional request budget, never prepaid shield. Discard
     * it on payer changes, full shield, damage, or unavailable provider. */
    public static Request request(double charge,double cap,double rate,double currentNative,
                                  double reference,double quantum,double carry) {
        if(!nonnegative(charge)||!positive(cap)||!positive(rate)||rate>1
            ||!nonnegative(currentNative)||!positive(reference)||!nonnegative(quantum)
            ||!nonnegative(carry)||charge>=cap||currentNative==0)return new Request(0,0);
        double missing=cap-charge;
        BigDecimal nativeMissing=decimal(missing).multiply(decimal(reference)).divide(HUNDRED,MC);
        BigDecimal budget=decimal(cap).multiply(decimal(rate)).multiply(decimal(reference))
            .divide(HUNDRED,MC).add(decimal(quantum>0?Math.min(carry,quantum):0));
        BigDecimal wanted=budget.min(nativeMissing).min(decimal(currentNative));
        if(quantum==0)return new Request(wanted.doubleValue(),0);
        BigDecimal q=decimal(quantum);
        BigDecimal whole=wanted.divide(q,0,RoundingMode.FLOOR).multiply(q);
        double remainder=budget.subtract(whole).max(BigDecimal.ZERO).min(q).doubleValue();
        // No fractional carry when limited by balance or remaining capacity.
        if(wanted.compareTo(budget)<0)remainder=0;
        return new Request(whole.doubleValue(),remainder);
    }
    /** Round toward the previous balance, never overdraw the permitted debit
     * because a native float/double setter rounds to a lower balance. */
    public static double boundedDebit(double before,double request,boolean floatStorage){
        if(!positive(before)||!positive(request)||request>before)return 0;
        double target=before-request;
        if(floatStorage){
            float f=(float)target;
            if(before-f>request)f=Math.nextUp(f);
            target=f;
        }else if(before-target>request)target=Math.nextUp(target);
        double actual=before-target;
        return positive(actual)&&actual<=request?actual:0;
    }
    public record Settlement(double nativeDebit,double shieldCredit,double baseMxp){}
    /** A verified, non-refunded receipt from the SAME selected physical pool.
     * No credit or XP for unconfirmed, zero, nonfinite, or oversized movement. */
    public static Settlement settle(double request,double actual,double reference) {
        if(!positive(request)||!positive(actual)||actual>request||!positive(reference))
            return new Settlement(0,0,0);
        double shield=normalized(actual,reference);
        double base=decimal(actual).multiply(THOUSAND).divide(decimal(reference),MC).doubleValue();
        return positive(shield)&&positive(base)?new Settlement(actual,shield,base):new Settlement(0,0,0);
    }
    /** No offline recharge, no catch-up burst, no clock rollback bypass. */
    public static boolean rechargeDue(long now,long lastDamage,long lastRecharge,int delay,int interval) {
        return now>=0&&delay>=0&&interval>0
            &&(lastDamage<0||now>=lastDamage&&now-lastDamage>=delay)
            &&(lastRecharge<0||now>=lastRecharge&&now-lastRecharge>=interval);
    }
}
