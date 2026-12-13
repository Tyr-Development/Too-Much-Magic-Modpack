package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Pinned native ID allowlists, not a generic interpretation of scroll consumption or mana debit. */
public final class MahouDirectPolicy {
    private MahouDirectPolicy(){}
    private static final Set<String> SCROLLS=Set.of(
        "mahoutsukai:scroll_mystic_eyes","mahoutsukai:scroll_black_flame",
        "mahoutsukai:scroll_prediction","mahoutsukai:scroll_death_collection",
        "mahoutsukai:scroll_fay_sight","mahoutsukai:scroll_reversion_eyes",
        "mahoutsukai:scroll_insight","mahoutsukai:scroll_butterfly_effect",
        "mahoutsukai:scroll_selective_displacement","mahoutsukai:scroll_borrowed_authority",
        "mahoutsukai:scroll_protective_displacement","mahoutsukai:scroll_damage_exchange",
        "mahoutsukai:scroll_immunity_exchange","mahoutsukai:scroll_ascension",
        "mahoutsukai:scroll_projectile_displacement",
        "mahoutsukai:scroll_projection",
        "mahoutsukai:scroll_strengthening",
        "mahoutsukai:scroll_reality_marble",
        "mahoutsukai:scroll_familiars_garden",
        "mahoutsukai:scroll_possess_entity",
        "mahoutsukai:scroll_recall_familiar",
        "mahoutsukai:scroll_swap_familiar",
        "mahoutsukai:scroll_damage_replication",
        "mahoutsukai:scroll_retribution");
    private static final Set<String> BOUNDARIES=Set.of(
        "mahoutsukai:mahoujin_alarm_barrier","mahoutsukai:mahoujin_displacement_barrier",
        "mahoutsukai:mahoujin_drain_life_barrier","mahoutsukai:mahoujin_gravity_barrier",
        "mahoutsukai:mahoujin_tangible_barrier");
    public static boolean channel(boolean armed,boolean alreadyObserved,boolean live,boolean heldByOwner){
        return armed&&!alreadyObserved&&live&&heldByOwner;
    }
    public static boolean scroll(String id,boolean nativeResult){
        return nativeResult&&id!=null&&SCROLLS.contains(id);
    }
    public static boolean boundary(String id,Boolean before,Boolean after){
        return id!=null&&BOUNDARIES.contains(id)&&Boolean.FALSE.equals(before)&&Boolean.TRUE.equals(after);
    }
}
