package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Only the audited personal item origins, never an arbitrary mana requester. */
public final class BotaniaDirectPolicy {
    private BotaniaDirectPolicy(){}
    private static final Set<String> ACTIONS=Set.of(
        "botania:dirt_rod","botania:cobble_rod","botania:skydirt_rod","botania:water_rod",
        "botania:tornado_rod","botania:fire_rod","botania:rainbow_rod",
        "botania:smelt_rod","botania:terraform_rod","botania:missile_rod",
        "botania:gravity_rod","botania:exchange_rod","botania:divining_rod","botania:flugel_eye","botania:king_key","botania:infinite_fruit","botania:terra_sword","botania:star_sword","botania:thunder_sword","botania:mana_gun","botania:ender_hand","botania:loki_ring","botania:aesir_ring","botania:astrolabe",
        "botania:vibrant_plains_rod",
        "botania:stormy_sea_rod",
        "botania:prismatic_lake_rod",
        "botania:thundering_peaks_rod",
        "botania:laputa_shard",
        "botania:horn_grass",
        "botania:horn_leaves",
        "botania:horn_snow",
        "botania:terra_pick",
        "extrabotany:bottled_pixie",
        "extrabotany:bottled_star",
        "extrabotany:photon_shotgun",
        "extrabotany:uuz_fan",
        "extrabotany:judah_oath",
        "extrabotany:holy_water_grenade",
        "extrabotany:zadkiel",
        "extrabotany:rod_of_discord",
        "extrabotany:first_fractal",
        "extrabotany:influx_waver",
        "extrabotany:star_wrath",
        "extrabotany:true_shadow_katana",
        "extrabotany:true_terrablade",
        "extrabotany:excalibur",
        "extrabotany:failnaught",
        "extrabotany:shadow_katana",
        "extrabotany:flamescion_weapon",
        "extrabotany:silver_bullet",
        "extrabotany:spear_of_subspace",
        "botania:terra_axe",
        "extrabotany:magic_finger",
        "extrabotany:void_archives",
        "extrabotany:camera",
        "extrabotany:infinite_wine",
        "extrabotany:gem_of_conquest",
        "extrabotany:feather_of_jingwei",
        "extrabotany:motor_accessory",
        "extrabotany:cosmic_car_key_accessory");
    public static boolean accepted(String id,boolean completed){
        return completed&&id!=null&&ACTIONS.contains(id);
    }
    public static boolean changedMotion(double x,double y,double z,boolean unchanged){
        return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z)&&!unchanged;
    }
    public static boolean activation(boolean before,boolean after){return !before&&after;}
}
