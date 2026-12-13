package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.NativeSpecialtyMath;
import io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NativeSpecialtyTest {
    @Test void flatRanksAndNativePierce(){
        for(int rank=0;rank<=5;rank++){
            assertEquals(8+rank*2,NativeSpecialtyMath.speed(8,1,rank*2));
            assertEquals(7+rank*4,NativeSpecialtyMath.pierce(7,rank*4));
        }
        assertEquals(22,NativeSpecialtyMath.speed(8,1.5,10));
        assertEquals(0,NativeSpecialtyMath.speed(0,1,10));
        assertEquals(-1,NativeSpecialtyMath.speed(-1,1,10));
        assertEquals(8,NativeSpecialtyMath.speed(8,1,-10));
        assertEquals(100000,NativeSpecialtyMath.speed(99999,1,10));
        assertEquals(8,NativeSpecialtyMath.speed(8,Double.NaN,10));
        assertEquals(8,NativeSpecialtyMath.speed(8,1,Double.POSITIVE_INFINITY));
        assertEquals(1000,NativeSpecialtyMath.pierce(990,20));
        assertEquals(1050,NativeSpecialtyMath.pierce(1050,20));
        assertEquals(7,NativeSpecialtyMath.pierce(7,-1));
        assertEquals(7,NativeSpecialtyMath.pierce(7,Double.NaN));
        assertEquals(7,NativeSpecialtyMath.pierce(7,Double.POSITIVE_INFINITY));
        assertTrue(Double.isNaN(NativeSpecialtyMath.pierce(Double.NaN,20)));
    }
    @Test void clientProjectionRetainsScopedFlatRule(){
        var flat=new MiningPredictionRules.Rule("flat","#minecraft:mineable/pickaxe","dragon_claw",10,false,false);
        var scale=new MiningPredictionRules.Rule("speed","*","",.5,false,false);
        var rules=MiningPredictionRules.decode(MiningPredictionRules.encode(List.of(flat,scale)));
        assertTrue(rules.contains(flat));
        assertTrue(rules.contains(scale));
        assertEquals(1.5,MiningPredictionRules.scale(rules,s->true,true,true));
        assertThrows(IllegalArgumentException.class,()->new MiningPredictionRules.Rule("flat","*","jawr_wolf_claw",10,false,false));
        assertThrows(IllegalArgumentException.class,()->new MiningPredictionRules.Rule("flat","*","dragon_claw",-1,false,false));
    }
    private static void parse(String fx){
        PathJson.read("test:specialty",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0],\"skills\":[{\"id\":\"test:skill\",\"effects\":["+fx+"]}]}").getAsJsonObject());
    }
    @Test void explicitFlatAndPierceSelectors(){
        String talons="""
            {"type":"break_speed_flat","target":"#minecraft:mineable/pickaxe","per_rank":2,"params":{"native_mining":"dragon_claw"}}
            """;
        String bite="""
            {"type":"scoped_armor_pierce","damage_tag":"minecraft:player_attack","per_rank":4,"params":{"native_attack":"dragon_form_melee"}}
            """;
        assertDoesNotThrow(()->parse(talons));
        assertThrows(IllegalArgumentException.class,()->parse(talons.replace("#minecraft:mineable/pickaxe","*")));
        assertThrows(IllegalArgumentException.class,()->parse(talons.replace("dragon_claw","jawr_wolf_claw")));
        assertDoesNotThrow(()->parse(bite));
        assertThrows(IllegalArgumentException.class,()->parse(bite.replace("minecraft:player_attack","*")));
        assertThrows(IllegalArgumentException.class,()->parse(bite.replace("minecraft:player_attack","minecraft:arrow")));
    }
    @Test void existingClawsAndNativeBreathStatusSchema(){
        assertDoesNotThrow(()->parse("""
            {"type":"melee_bonus","damage_tag":"minecraft:player_attack","per_rank":2,"params":{"native_attack":"dragon_form_melee"}}
            """));
        String breath="""
            {"type":"status_on_hit","damage_tag":"dragonsurvival:forest_breath","per_rank":1,"params":{"native_attack":"dragon_breath","delivery":"any","effect":"minecraft:slowness","amplifier":1,"duration_ticks":60,"chance":1,"cooldown_ticks":0}}
            """;
        assertDoesNotThrow(()->parse(breath));
        assertThrows(IllegalArgumentException.class,()->parse(breath.replace("dragonsurvival:forest_breath","minecraft:magic")));
    }
}
