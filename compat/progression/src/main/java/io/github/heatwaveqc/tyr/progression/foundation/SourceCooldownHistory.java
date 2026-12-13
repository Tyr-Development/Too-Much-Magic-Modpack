package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Legacy source timestamps; intentionally distinct from deadline-based proc cooldowns.
 * Host serializes access on the logical server thread. */
public final class SourceCooldownHistory {
    private final Map<UUID,Map<String,Long>> players=new HashMap<>();
    public boolean claim(UUID player,String key,long now,int ticks){
        var recent=players.computeIfAbsent(player,ignored->new HashMap<>());
        long last=recent.getOrDefault(key,Long.MIN_VALUE);
        if(last!=Long.MIN_VALUE&&now>=last&&now-last<ticks)return false;
        recent.put(key,now);
        return true;
    }
    public Set<String> keys(UUID player){return Set.copyOf(players.getOrDefault(player,Map.of()).keySet());}
    public Long last(UUID player,String key){return players.getOrDefault(player,Map.of()).get(key);}
    public void reset(UUID player,String key,Long expected){
        if(!Objects.equals(last(player,key),expected))throw new IllegalStateException("Cooldown changed");
        var rows=players.get(player);
        if(rows!=null){rows.remove(key);if(rows.isEmpty())players.remove(player);}
    }
    public void forget(UUID player){players.remove(player);}
    public void clear(){players.clear();}
}
