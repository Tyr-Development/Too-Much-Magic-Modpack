package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Legacy transient last-aggressor semantics. #925 owns the proposed multi-aggressor redesign. */
public final class RetaliationHistory {
    private record Entry(UUID attacker,long until){}
    private final Map<UUID,Entry> entries=new HashMap<>();
    public void record(UUID mob,UUID attacker,long now){entries.put(mob,new Entry(attacker,now+600));}
    public boolean recent(UUID mob,UUID attacker,long now){
        var e=entries.get(mob);
        return e!=null&&e.attacker().equals(attacker)&&now<=e.until();
    }
    public void expire(long now){entries.entrySet().removeIf(e->e.getValue().until()<now);}
    public void forget(UUID attacker){entries.entrySet().removeIf(e->e.getValue().attacker().equals(attacker));}
    public void clear(){entries.clear();}
}
