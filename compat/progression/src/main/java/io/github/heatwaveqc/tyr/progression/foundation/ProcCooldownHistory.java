package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One transient cooldown store, scoped by owner and configured occurrence. */
public final class ProcCooldownHistory {
    private final Map<UUID,Map<String,Long>> players=new HashMap<>();
    public Map<String,Long> observe(UUID player,long now){
        var map=players.computeIfAbsent(player,ignored->new HashMap<>());
        if(map.size()>256)map.entrySet().removeIf(entry->entry.getValue()<=now);
        return map;
    }
    public void forget(UUID player){players.remove(player);}
    public void clear(){players.clear();}
}
