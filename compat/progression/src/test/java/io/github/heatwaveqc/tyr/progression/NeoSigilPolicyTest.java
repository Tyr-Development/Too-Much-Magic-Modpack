package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.NeoSigilPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.NeoSigilPolicy.Context;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NeoSigilPolicyTest {
    @Test void manualToggleOnlyKnownOffToOn(){
        for(String id:new String[]{"fast_miner","frost","green_grove","magnetism","phantom_bridge","suppression"}){
            String key="neovitae:"+id;
            assertTrue(NeoSigilPolicy.toggle(key,false,true));
            assertFalse(NeoSigilPolicy.toggle(key,true,true));
            assertFalse(NeoSigilPolicy.toggle(key,true,false));
            assertFalse(NeoSigilPolicy.toggle(key,false,false));
            assertFalse(NeoSigilPolicy.toggle(key,null,true));
        }
        assertFalse(NeoSigilPolicy.toggle("neovitae:air",false,true));
    }
    @Test void effectResultAndContextAreNotUniversal(){
        assertTrue(NeoSigilPolicy.directReturn("neovitae:air",Context.AIR,true));
        assertTrue(NeoSigilPolicy.directReturn("neovitae:green_grove",Context.BLOCK,true));
        assertFalse(NeoSigilPolicy.directReturn("neovitae:green_grove",Context.AIR,true));
        assertFalse(NeoSigilPolicy.directReturn("neovitae:air",Context.AIR,false));
        for(String id:new String[]{"blood_light","necromancy","divination","teleposition","water","lava","seer"})
            assertFalse(NeoSigilPolicy.directReturn("neovitae:"+id,Context.AIR,true));
        for(Context context:new Context[]{Context.AIR,Context.BLOCK}){
            assertTrue(NeoSigilPolicy.directReturn("neovitae:void",context,true));
            assertFalse(NeoSigilPolicy.directReturn("neovitae:void",context,false));
            assertTrue(NeoSigilPolicy.scoped("neovitae:water",context));
            assertTrue(NeoSigilPolicy.scoped("neovitae:lava",context));
        }
        assertTrue(NeoSigilPolicy.directReturn("neovitae:bound_treasures",Context.AIR,true));
        assertFalse(NeoSigilPolicy.directReturn("neovitae:bound_treasures",Context.BLOCK,true));
        assertTrue(NeoSigilPolicy.scoped("neovitae:teleposition",Context.AIR));
        assertFalse(NeoSigilPolicy.scoped("neovitae:teleposition",Context.BLOCK));
        assertTrue(NeoSigilPolicy.scoped("neovitae:blood_light",Context.BLOCK));
        assertTrue(NeoSigilPolicy.scoped("neovitae:blood_light",Context.AIR));
        assertTrue(NeoSigilPolicy.scoped("neovitae:necromancy",Context.AIR));
        assertFalse(NeoSigilPolicy.scoped("neovitae:necromancy",Context.ENTITY));
    }
    @Test void simulationAndDimensionChangeRequireExactNativeEvidence(){
        assertTrue(NeoSigilPolicy.actualFill(true,true));
        assertFalse(NeoSigilPolicy.actualFill(false,true));
        assertFalse(NeoSigilPolicy.actualFill(true,false));
        assertTrue(NeoSigilPolicy.completionWorld("neovitae:teleposition",false));
        assertTrue(NeoSigilPolicy.completionWorld("neovitae:water",true));
        assertFalse(NeoSigilPolicy.completionWorld("neovitae:water",false));
    }
}
