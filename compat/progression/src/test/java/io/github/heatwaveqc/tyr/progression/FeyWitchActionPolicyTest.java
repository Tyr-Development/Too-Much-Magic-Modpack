package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.FeyWitchActionPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FeyWitchActionPolicyTest {
    @Test void onlyAcceptedOwnedCompanionsAndActualBossSummons(){
        for(String type:new String[]{"spring_pixie","summer_pixie","autumn_pixie","winter_pixie","mandragora","shroomling","bee_knight","bellsnickel","spring_tree_ent","summer_tree_ent","autumn_tree_ent","winter_tree_ent"}){
            String id="feywild:summoning_scroll_"+type;
            assertTrue(FeyWitchActionPolicy.summon(id,true,true,true));
            assertFalse(FeyWitchActionPolicy.summon(id,true,true,false));
            assertFalse(FeyWitchActionPolicy.summon(id,false,true,true));
            assertFalse(FeyWitchActionPolicy.summon(id,true,false,true));
        }
        for(String type:new String[]{"oberon","queen_titania","ashen_lord","queen_mab"}){
            String id="feywild:summoning_scroll_"+type;
            assertTrue(FeyWitchActionPolicy.summon(id,true,true,false));
            assertFalse(FeyWitchActionPolicy.summon(id,false,true,false));
            assertFalse(FeyWitchActionPolicy.summon(id,true,false,false));
        }
        assertFalse(FeyWitchActionPolicy.summon("feywild:pixie_orb",true,true,true));
        assertFalse(FeyWitchActionPolicy.summon(null,true,true,true));
    }
    @Test void acceptedDustAndActualWhistleArrival(){
        assertTrue(FeyWitchActionPolicy.dust("feywild:fey_dust",true,true));
        assertFalse(FeyWitchActionPolicy.dust("feywild:fey_dust",false,true));
        assertFalse(FeyWitchActionPolicy.dust("feywild:fey_dust",true,false));
        assertTrue(FeyWitchActionPolicy.whistle("hexerei:broom_whistle",true,true,true,true));
        assertFalse(FeyWitchActionPolicy.whistle("hexerei:broom_whistle",false,true,true,true));
        assertFalse(FeyWitchActionPolicy.whistle("hexerei:broom_whistle",true,false,true,true));
        assertFalse(FeyWitchActionPolicy.whistle("hexerei:broom_whistle",true,true,false,true));
        assertFalse(FeyWitchActionPolicy.whistle("hexerei:broom_whistle",true,true,true,false));
        assertFalse(FeyWitchActionPolicy.whistle("hexerei:dowsing_rod",true,true,true,true));
    }
}
