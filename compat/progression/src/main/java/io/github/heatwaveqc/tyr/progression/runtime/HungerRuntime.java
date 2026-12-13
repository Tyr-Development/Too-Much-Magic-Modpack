package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.HungerExhaustion;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** One settlement and one history entry per player, not per bound handler. */
final class HungerRuntime {
    private HungerRuntime(){}
    private static final HungerExhaustion HISTORY=new HungerExhaustion();

    static void tick(ServerPlayer player){
        var food=player.getFoodData();
        HISTORY.observe(player.getUUID(),food.getExhaustionLevel(),player.isCreative()||player.isSpectator(),()->{
            var contributions=new HungerExhaustion.Contributions();
            EffectHandlers.dispatch(player,EffectHandlers.EXHAUSTION,(handler,effect,rank)->
                handler.contributeExhaustion(contributions,rank));
            return contributions;
        }).ifPresent(food::setExhaustion);
    }
    static void forget(ServerPlayer player){HISTORY.forget(player.getUUID());}
    static void serverStopped(ServerStoppedEvent event){HISTORY.clear();}
}
