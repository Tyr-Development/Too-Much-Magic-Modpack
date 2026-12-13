package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.DirectMagicPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DirectMagicPolicyTest {
    @Test void auditedJawrActivationsOnly(){
        for(String id:new String[]{"bat_form","wolf_form","werewolf_form","speed","night_vision","blood_scent"}){
            assertTrue(DirectMagicPolicy.jawrActivation("witchery:"+id,true));
            assertFalse(DirectMagicPolicy.jawrActivation("witchery:"+id,false));
        }
        for(String id:new String[]{"bite","drink_blood","night_howl","pack_summon","transfix","death_teleport"})
            assertFalse(DirectMagicPolicy.jawrActivation("witchery:"+id,true));
        assertFalse(DirectMagicPolicy.jawrActivation(null,true));
        assertFalse(DirectMagicPolicy.jawrActivation("other:bat_form",true));
    }
    @Test void unicornRequiresAcceptedSameRiderActivation(){
        assertTrue(DirectMagicPolicy.unicornEffect(true,true,true));
        assertFalse(DirectMagicPolicy.unicornEffect(false,true,true));
        assertFalse(DirectMagicPolicy.unicornEffect(true,false,true));
        assertFalse(DirectMagicPolicy.unicornEffect(true,true,false));
    }
}
