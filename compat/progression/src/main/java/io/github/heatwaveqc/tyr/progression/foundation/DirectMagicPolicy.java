package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Exact native IDs with audited activation-return semantics; not a generic true=success rule. */
public final class DirectMagicPolicy {
    private DirectMagicPolicy(){}
    private static final Set<String> JAWR_ACTIVATIONS=Set.of(
        "witchery:bat_form","witchery:wolf_form","witchery:werewolf_form",
        "witchery:speed","witchery:night_vision","witchery:blood_scent");
    public static boolean jawrActivation(String id,boolean nativeResult){
        return nativeResult&&id!=null&&JAWR_ACTIVATIONS.contains(id);
    }
    public static boolean unicornEffect(boolean accepted,boolean sameRider,boolean activating){
        return accepted&&sameRider&&activating;
    }
}
