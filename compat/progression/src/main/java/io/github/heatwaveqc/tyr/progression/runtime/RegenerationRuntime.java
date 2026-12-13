package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import net.minecraft.server.level.ServerPlayer;

/** One summed healing settlement at the original mechanical tick phase. */
final class RegenerationRuntime {
    private RegenerationRuntime(){}
    private static final String LAST_DAMAGE="tyr_progression:last_regeneration_damage";
    static void damaged(ServerPlayer p){
        if(EffectRuntime.hasActive(p,"delayed_regeneration"))
            ProgressionApi.setMode(p,LAST_DAMAGE,Long.toString(p.server.overworld().getGameTime()));
    }
    static void tick(ServerPlayer p){
        long now=p.server.overworld().getGameTime(),hurt=ProcRuntime.readTime(p,LAST_DAMAGE,-1);
        double[] healing={0};
        EffectHandlers.dispatch(p,EffectHandlers.REGENERATION,(h,e,r)->healing[0]+=h.regeneration(p.tickCount,now,hurt,r));
        if(healing[0]>0&&!FeignDeath.active(p)&&p.getHealth()<p.getMaxHealth())p.heal((float)Math.min(20,healing[0]));
    }
}
