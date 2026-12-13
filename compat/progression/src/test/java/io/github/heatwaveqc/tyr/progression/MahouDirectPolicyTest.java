package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.MahouDirectPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MahouDirectPolicyTest {
    @Test void scrollAllowlistAndNativeResult(){
        for(String id:new String[]{"mystic_eyes","black_flame","prediction","death_collection","fay_sight","reversion_eyes","insight","butterfly_effect","selective_displacement","borrowed_authority","protective_displacement","damage_exchange","immunity_exchange","ascension","projectile_displacement","projection","strengthening","reality_marble","familiars_garden","possess_entity","recall_familiar","swap_familiar","damage_replication","retribution"}){
            assertTrue(MahouDirectPolicy.scroll("mahoutsukai:scroll_"+id,true));
            assertFalse(MahouDirectPolicy.scroll("mahoutsukai:scroll_"+id,false));
        }
        for(String id:new String[]{"gandr","fallen_down","summon_familiar","boundary_drain_life","cup_of_heaven","mystic_staff"})
            assertFalse(MahouDirectPolicy.scroll("mahoutsukai:scroll_"+id,true));
        assertFalse(MahouDirectPolicy.scroll(null,true));
        assertFalse(MahouDirectPolicy.scroll("other:scroll_ascension",true));
    }
    @Test void channelRequiresFreshArmedLiveOwnedEffect(){
        assertTrue(MahouDirectPolicy.channel(true,false,true,true));
        assertFalse(MahouDirectPolicy.channel(false,false,true,true));
        assertFalse(MahouDirectPolicy.channel(true,true,true,true));
        assertFalse(MahouDirectPolicy.channel(true,false,false,true));
        assertFalse(MahouDirectPolicy.channel(true,false,true,false));
    }
    @Test void boundaryOnlyKnownOffToOn(){
        for(String id:new String[]{"alarm_barrier","displacement_barrier","drain_life_barrier","gravity_barrier","tangible_barrier"}){
            String key="mahoutsukai:mahoujin_"+id;
            assertTrue(MahouDirectPolicy.boundary(key,false,true));
            assertFalse(MahouDirectPolicy.boundary(key,true,false));
            assertFalse(MahouDirectPolicy.boundary(key,true,true));
            assertFalse(MahouDirectPolicy.boundary(key,false,false));
            assertFalse(MahouDirectPolicy.boundary(key,null,true));
            assertFalse(MahouDirectPolicy.boundary(key,false,null));
        }
        assertFalse(MahouDirectPolicy.boundary("mahoutsukai:mahoujin_raise_enclosure",false,true));
        assertFalse(MahouDirectPolicy.boundary("other:mahoujin_alarm_barrier",false,true));
    }
}
