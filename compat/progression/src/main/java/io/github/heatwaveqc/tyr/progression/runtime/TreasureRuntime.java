package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/** Loot-context consumers share the compiled treasure capability without rerolling twice. */
final class TreasureRuntime {
    private TreasureRuntime(){}
    static boolean unlocked(ServerPlayer p){
        boolean[] found={false};
        EffectHandlers.dispatch(p,EffectHandlers.TREASURE,(h,e,r)->found[0]=true);
        return found[0];
    }
    static boolean matches(ServerPlayer p,BlockState block){
        boolean[] found={false};
        EffectHandlers.dispatch(p,EffectHandlers.TREASURE,(h,e,r)->{if(!found[0])found[0]=h.matchesBlock(block);});
        return found[0];
    }
}
