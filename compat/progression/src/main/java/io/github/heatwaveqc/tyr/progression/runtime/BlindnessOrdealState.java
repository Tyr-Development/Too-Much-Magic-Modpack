package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import net.minecraft.server.level.ServerPlayer;

/** Shared compatibility boundary for the still-legacy blindness ordeal. */
public final class BlindnessOrdealState {
    private BlindnessOrdealState(){}
    public static final String MODE="tyr_progression:blind_ordeal";
    public static boolean protectsBlindness(ServerPlayer player){
        return ProgressionApi.mode(player,MODE,"off").equals("active")
            &&EffectRuntime.hasActive(player,"blindness_ordeal");
    }
}
