package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.SourceCooldownHistory;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Native source cooldown state and operator recovery; no award calculation. */
public final class SourceCooldownRuntime {
    private SourceCooldownRuntime(){}
    private static final SourceCooldownHistory HISTORY=new SourceCooldownHistory();
    public static boolean claim(UUID p,String key,long now,int ticks){return HISTORY.claim(p,key,now,ticks);}
    public static Long last(UUID p,String key){return HISTORY.last(p,key);}
    public static Set<String> keys(ServerPlayer p){
        var keys=new TreeSet<String>();
        for(var system:PathRegistry.economies().values()){
            if(system.magic())continue;
            for(int i=0;i<system.sources().size();i++)
                if(system.sources().get(i).cooldownTicks()>0)keys.add(system.id()+"/"+i);
        }
        keys.addAll(HISTORY.keys(p.getUUID()));
        return Set.copyOf(keys);
    }
    public static void reset(ServerPlayer p,String key,Long expected){
        if(p.getServer()==null||!p.getServer().isSameThread())throw new IllegalStateException("Server thread required");
        HISTORY.reset(p.getUUID(),key,expected);
    }
    public static void forget(UUID p){HISTORY.forget(p);}
    static void serverStopped(ServerStoppedEvent event){HISTORY.clear();}
}
