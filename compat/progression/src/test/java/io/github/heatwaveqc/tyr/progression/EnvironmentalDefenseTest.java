package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.foundation.ConditionSpec;
import io.github.heatwaveqc.tyr.progression.foundation.Comparison;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.EnvironmentalMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EnvironmentalDefenseTest {
    private static void effect(String json){
        PathJson.read("test:environment",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0],\"skills\":[{\"id\":\"test:skill\",\"effects\":["+json+"]}]}").getAsJsonObject());
    }
    @Test void standingDaylightAndFluidConditionInputs(){
        assertEquals("#dragonsurvival:is_grassy",ConditionSpec.standingTarget("#dragonsurvival:is_grassy"));
        assertEquals("minecraft:grass_block",ConditionSpec.standingTarget("minecraft:grass_block"));
        assertEquals(10,ConditionSpec.threshold(10,0,15));
        assertDoesNotThrow(()->Comparison.fromKey(">="));
        assertEquals("submerged_lava",ConditionSpec.movementState("submerged_lava"));
        assertEquals("swimming",ConditionSpec.movementState("swimming"));
        assertThrows(IllegalArgumentException.class,()->ConditionSpec.standingTarget("*"));
        assertThrows(IllegalArgumentException.class,()->ConditionSpec.threshold(16,0,15));
        assertThrows(IllegalArgumentException.class,()->ConditionSpec.movementState("unknown"));
        // Actual Eligibility compilation and native condition results require the game classpath.
    }
    @Test void reductionRequiresExplicitSourceAndBoundedRate(){
        String json="""
            {"type":"post_armor_damage_reduction","damage_tag":"test:physical","per_rank":0.05}
            """;
        assertDoesNotThrow(()->effect(json));
        assertDoesNotThrow(()->effect(json.replace("test:physical","#test:physical")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("test:physical","*")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("test:physical","")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("0.05","1.1")));
    }
    @Test void existingRegenerationCanOperateDuringCombat(){
        assertDoesNotThrow(()->effect("""
            {"type":"delayed_regeneration","per_rank":0.4,"params":{"interval_ticks":20,"after_damage_ticks":0}}
            """));
        assertDoesNotThrow(()->effect("{\"type\":\"direct_dodge\",\"per_rank\":0.02}"));
    }
    @Test void effectiveDaylightAndRemainingDamage(){
        assertEquals(15,EnvironmentalMath.daylight(15,0));
        assertEquals(10,EnvironmentalMath.daylight(15,5));
        assertEquals(9,EnvironmentalMath.daylight(15,6));
        assertEquals(4,EnvironmentalMath.daylight(15,11));
        assertEquals(0,EnvironmentalMath.daylight(4,11));
        assertEquals(0,EnvironmentalMath.daylight(-1,0));
        assertEquals(15,EnvironmentalMath.daylight(100,-1));
        assertEquals(1,EnvironmentalMath.remainingMultiplier(.05,0),1e-9);
        assertEquals(.95,EnvironmentalMath.remainingMultiplier(.05,1),1e-9);
        assertEquals(.75,EnvironmentalMath.remainingMultiplier(.05,5),1e-9);
        assertEquals(3,4*EnvironmentalMath.remainingMultiplier(.05,5),1e-9);
        assertEquals(.5625,EnvironmentalMath.remainingMultiplier(.05,5)*EnvironmentalMath.remainingMultiplier(.05,5),1e-9);
        assertEquals(0,EnvironmentalMath.remainingMultiplier(.5,5),1e-9);
        assertEquals(1,EnvironmentalMath.remainingMultiplier(Double.NaN,5),1e-9);
        assertEquals(1,EnvironmentalMath.remainingMultiplier(-.1,5),1e-9);
    }
}
