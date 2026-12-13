package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.HitStreakHistory;
import io.github.heatwaveqc.tyr.progression.foundation.OffensivePolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The same native clock and dimension boundary as the former MechanicalEffects map. */
public final class HitStreakRuntime {
    private HitStreakRuntime(){}
    private static final HitStreakHistory HISTORY=new HitStreakHistory();
    public static int count(ServerPlayer p,String occurrence,LivingEntity target,OffensivePolicy.HitStreak config){
        return HISTORY.count(p.getUUID(),occurrence,target.getUUID(),p.level().dimension().location().toString(),
            p.server.overworld().getGameTime(),config.sameTarget());
    }
    public static void credit(ServerPlayer p,String occurrence,LivingEntity target,OffensivePolicy.HitStreak config){
        HISTORY.credit(p.getUUID(),occurrence,target.getUUID(),p.level().dimension().location().toString(),
            p.server.overworld().getGameTime(),config);
    }
    static void forget(ServerPlayer p){HISTORY.forget(p.getUUID());}
    static void serverStopped(ServerStoppedEvent event){HISTORY.clear();}
}
