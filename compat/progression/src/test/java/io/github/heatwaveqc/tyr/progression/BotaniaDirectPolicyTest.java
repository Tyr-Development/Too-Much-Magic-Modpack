package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BotaniaDirectPolicyTest {
    @Test void onlyAuditedRodsAndActualCompletion(){
        for(String id:new String[]{"dirt_rod","cobble_rod","skydirt_rod","water_rod","tornado_rod","fire_rod","rainbow_rod","smelt_rod","terraform_rod","missile_rod","gravity_rod","exchange_rod","divining_rod","flugel_eye","king_key","infinite_fruit","terra_sword","star_sword","thunder_sword","mana_gun","ender_hand","loki_ring","aesir_ring","astrolabe"}){
            assertTrue(BotaniaDirectPolicy.accepted("botania:"+id,true));
            assertFalse(BotaniaDirectPolicy.accepted("botania:"+id,false));
        }
        for(String id:new String[]{"botania:mana_tablet","botania:mana_ring","botania:manasteel_pick","botania:mana_spreader","extrabotany:missile_rod"})
            assertFalse(BotaniaDirectPolicy.accepted(id,true));
        for(String id:new String[]{"botania:vibrant_plains_rod","botania:stormy_sea_rod","botania:prismatic_lake_rod","botania:thundering_peaks_rod","botania:laputa_shard","botania:horn_grass","botania:horn_leaves","botania:horn_snow","botania:terra_pick","extrabotany:bottled_pixie","extrabotany:bottled_star","extrabotany:photon_shotgun","extrabotany:uuz_fan","extrabotany:judah_oath","extrabotany:holy_water_grenade","extrabotany:zadkiel","extrabotany:rod_of_discord","extrabotany:first_fractal","extrabotany:influx_waver","extrabotany:star_wrath","extrabotany:true_shadow_katana","extrabotany:true_terrablade","extrabotany:excalibur","extrabotany:failnaught","extrabotany:shadow_katana","extrabotany:flamescion_weapon","extrabotany:silver_bullet","extrabotany:spear_of_subspace"}){
            assertTrue(BotaniaDirectPolicy.accepted(id,true));
            assertFalse(BotaniaDirectPolicy.accepted(id,false));
        }
        assertFalse(BotaniaDirectPolicy.accepted("extrabotany:mana_driver_ring",true));
        for(String id:new String[]{"botania:terra_axe","extrabotany:magic_finger","extrabotany:void_archives","extrabotany:camera","extrabotany:infinite_wine","extrabotany:gem_of_conquest","extrabotany:feather_of_jingwei","extrabotany:motor_accessory","extrabotany:cosmic_car_key_accessory"}){
            assertTrue(BotaniaDirectPolicy.accepted(id,true));
            assertFalse(BotaniaDirectPolicy.accepted(id,false));
        }
        assertFalse(BotaniaDirectPolicy.accepted("extrabotany:core_of_the_void",true));
        assertFalse(BotaniaDirectPolicy.accepted(null,true));
        assertTrue(BotaniaDirectPolicy.changedMotion(1,0,0,false));
        assertFalse(BotaniaDirectPolicy.changedMotion(1,0,0,true));
        assertFalse(BotaniaDirectPolicy.changedMotion(Double.NaN,0,0,false));
        assertFalse(BotaniaDirectPolicy.changedMotion(0,Double.POSITIVE_INFINITY,0,false));
        assertTrue(BotaniaDirectPolicy.activation(false,true));
        assertFalse(BotaniaDirectPolicy.activation(true,true));
        assertFalse(BotaniaDirectPolicy.activation(true,false));
        assertFalse(BotaniaDirectPolicy.activation(false,false));
    }
}
