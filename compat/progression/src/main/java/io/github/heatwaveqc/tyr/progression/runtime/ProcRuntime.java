package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.foundation.ProcPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.ProcCooldownHistory;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Shared proc state and authoritative RNG; called by legacy and compiled handlers. */
public final class ProcRuntime {
    private ProcRuntime(){}
    private static final ProcCooldownHistory HISTORY=new ProcCooldownHistory();
    public static boolean roll(ServerPlayer p,String occurrence,ProcPolicy.Cooldown config,double chance){
        if(chance<=0)return false;
        long now=p.server.overworld().getGameTime();
        var map=HISTORY.observe(p.getUUID(),now);
        int delay=config.ticks();
        String key=ProcPolicy.savedKey(occurrence);
        long until=config.persistent()?readTime(p,key,0):map.getOrDefault(occurrence,0L);
        if(ProcPolicy.coolingDown(now,until,delay))return false;
        // Retain old NaN comparison behavior as well as RNG order (validated inputs are finite).
        if(p.getRandom().nextDouble()>=Math.min(1,chance))return false;
        if(delay>0){
            if(config.persistent())ProgressionApi.setMode(p,key,Long.toString(now+delay));
            else map.put(occurrence,now+delay);
        }
        return true;
    }
    static long readTime(ServerPlayer p,String key,long fallback){
        try{return Long.parseLong(ProgressionApi.mode(p,key,Long.toString(fallback)));}
        catch(NumberFormatException bad){return fallback;}
    }
    static void forget(ServerPlayer p){HISTORY.forget(p.getUUID());}
    static void serverStopped(ServerStoppedEvent e){HISTORY.clear();}
}
