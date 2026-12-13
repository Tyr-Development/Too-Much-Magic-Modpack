package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Explicit, small personal-action census for the exact Feywild and Hexerei providers. */
public final class FeyWitchActionPolicy {
    private FeyWitchActionPolicy(){}
    private static final Set<String> COMPANIONS=Set.of(
        "feywild:summoning_scroll_spring_pixie",
        "feywild:summoning_scroll_summer_pixie",
        "feywild:summoning_scroll_autumn_pixie",
        "feywild:summoning_scroll_winter_pixie",
        "feywild:summoning_scroll_mandragora",
        "feywild:summoning_scroll_shroomling",
        "feywild:summoning_scroll_bee_knight",
        "feywild:summoning_scroll_bellsnickel",
        "feywild:summoning_scroll_spring_tree_ent",
        "feywild:summoning_scroll_summer_tree_ent",
        "feywild:summoning_scroll_autumn_tree_ent",
        "feywild:summoning_scroll_winter_tree_ent");
    private static final Set<String> BOSSES=Set.of(
        "feywild:summoning_scroll_oberon",
        "feywild:summoning_scroll_queen_titania",
        "feywild:summoning_scroll_ashen_lord",
        "feywild:summoning_scroll_queen_mab");
    public static boolean summon(String id,boolean accepted,boolean live,boolean actorOwned){
        return accepted&&live&&id!=null&&(BOSSES.contains(id)||(COMPANIONS.contains(id)&&actorOwned));
    }
    public static boolean dust(String id,boolean accepted,boolean sameWorld){
        return "feywild:fey_dust".equals(id)&&accepted&&sameWorld;
    }
    public static boolean whistle(String id,boolean live,boolean sameWorld,boolean moved,boolean arrived){
        return "hexerei:broom_whistle".equals(id)&&live&&sameWorld&&moved&&arrived;
    }
}
