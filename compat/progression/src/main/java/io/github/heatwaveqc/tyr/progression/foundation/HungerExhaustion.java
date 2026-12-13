package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Server-thread transient exhaustion history, independent of configuration lifetime. */
public final class HungerExhaustion {
    /** A fresh, event-local reducer. Multiplicative discipline and additive efficiency are distinct. */
    public static final class Contributions {
        private boolean discipline;
        private double efficiency;
        public void discipline(){discipline=true;}
        public void addEfficiency(double perRank,int rank){efficiency+=perRank*rank;}
        public double scale(){return (discipline?0.5:1)*Math.max(.05,1-efficiency);}
    }

    private final Map<UUID,Float> previous=new HashMap<>();

    /** Observe even without a skill; enabling one later must not reset the baseline. */
    public Optional<Float> observe(UUID player,float now,boolean exempt,Supplier<Contributions> contributions){
        Float old=previous.put(player,now);
        if(old==null||exempt)return Optional.empty();
        double scale=contributions.get().scale();
        if(now>old&&scale<1){
            float reduced=old+(now-old)*(float)scale;
            previous.put(player,reduced);
            return Optional.of(reduced);
        }
        return Optional.empty();
    }
    public void forget(UUID player){previous.remove(player);}
    public void clear(){previous.clear();}
}
