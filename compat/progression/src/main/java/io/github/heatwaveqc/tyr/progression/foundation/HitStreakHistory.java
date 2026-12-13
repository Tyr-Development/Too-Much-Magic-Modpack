package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-thread transient streaks scoped by player and configured occurrence. */
public final class HitStreakHistory {
    private record Streak(UUID target,String dimension,long until,int count){}
    private final Map<UUID,Map<String,Streak>> players=new HashMap<>();
    public int count(UUID player,String occurrence,UUID target,String dimension,long now,boolean sameTarget){
        var map=players.get(player);var s=map==null?null:map.get(occurrence);
        return s!=null&&s.until()>=now&&s.dimension().equals(dimension)
            &&(!sameTarget||s.target().equals(target))?s.count():0;
    }
    public void credit(UUID player,String occurrence,UUID target,String dimension,long now,OffensivePolicy.HitStreak policy){
        var map=players.computeIfAbsent(player,k->new HashMap<>());
        map.entrySet().removeIf(x->x.getValue().until()<now);
        if(map.size()>=64&&!map.containsKey(occurrence))return;
        int prior=count(player,occurrence,target,dimension,now,policy.sameTarget());
        int count=EffectMath.nextStreak(prior,policy.maxStacks(),prior>0);
        map.put(occurrence,new Streak(target,dimension,now+policy.expiry(),count));
    }
    public void forget(UUID player){players.remove(player);}
    public void clear(){players.clear();}
}
