package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Configured occurrence is the identity, not attribute name or effect value. */
public final class AttributeProjectionPolicy {
    private AttributeProjectionPolicy(){}
    public record Config(String attribute,String operation,double perRank,Double positiveCap){
        public static Config decode(Definition.Effect e){
            if(e.attribute().isEmpty())throw new IllegalArgumentException("Attribute handler requires attribute");
            if(!Set.of("add_value","add_multiplied_base","add_multiplied_total").contains(e.operation()))
                throw new IllegalArgumentException("Bad attribute operation");
            var p=e.params();
            Double cap=p.containsKey("max_contribution")?ParameterValues.number(p,"max_contribution",0,0,1000000):null;
            return new Config(e.attribute(),e.operation(),e.amountPerRank(),cap);
        }
        public Contribution contribution(String occurrence,int rank){
            double amount=perRank*rank;
            if(positiveCap!=null&&amount>0)amount=AttributeCap.suppressBonuses(amount,positiveCap);
            return new Contribution(occurrence,attribute,operation,amount);
        }
    }
    public record Contribution(String occurrence,String attribute,String operation,double amount){}
    public static boolean changed(double oldAmount,Object oldOperation,double amount,Object operation){
        return oldAmount!=amount||!Objects.equals(oldOperation,operation);
    }
    /** Remove only previous session-owned IDs no longer desired on their original attribute. */
    public static <K,V> Map<K,V> stale(Map<K,V> previous,Map<K,V> desired){
        var stale=new LinkedHashMap<K,V>();
        previous.forEach((key,value)->{if(!Objects.equals(desired.get(key),value))stale.put(key,value);});
        return stale;
    }
}
