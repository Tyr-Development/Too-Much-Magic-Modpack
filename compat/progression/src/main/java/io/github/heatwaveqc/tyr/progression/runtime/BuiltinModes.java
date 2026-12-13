package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.ModeRegistry;
import net.minecraft.server.level.ServerPlayer;

/** Composition root: historical saved keys, actions, messages and transition hooks. */
final class BuiltinModes {
    private BuiltinModes(){}
    static void registerAll(ModeRegistry<ServerPlayer> registry){
        registry.register(new ModeRegistry.Spec("armor","tyr_progression:armor_lock","armor_lock","on","on","off",null,
            "Armor Lock","Armor Lock not unlocked","off"),new ModeRegistry.Hooks<>(){});
        registry.register(new ModeRegistry.Spec("treasure","tyr_progression:treasure_mode","treasure_hand","fortune","fortune","silk",null,
            "Treasure Hand","Treasure Hand not unlocked","fortune"),new ModeRegistry.Hooks<>(){});
        registry.register(new ModeRegistry.Spec("glide","tyr_progression:momentum_glide","momentum_glide","off","on","off",null,
            "Momentum Glide","Momentum Glide requires verified dragon defeat and mastery","off"),new ModeRegistry.Hooks<>(){
                @Override public void afterToggle(ServerPlayer p,String from,String to){VirtualElytra.reconcile(p,true);}
            });
        registry.register(new ModeRegistry.Spec("ordeal",BlindnessOrdealState.MODE,"blindness_ordeal","off","active","off","done",
            "Blindness Ordeal","Blindness Ordeal unavailable","off"),new ModeRegistry.Hooks<>(){
                @Override public void beforeToggle(ServerPlayer p,String from,String to){if(to.equals("off"))OrdealRuntime.removeBlindness(p);}
                @Override public void afterAdmin(ServerPlayer p,String from,String to){
                    if(from.equals("active")&&to.equals("off"))OrdealRuntime.removeBlindness(p);
                }
                @Override public void forget(ServerPlayer p){OrdealRuntime.forget(p);}
            });
    }
}
