package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.HarvestDropReceipt;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FluidHarvestEffectsTest {
    @Test void exactIdentityLocationAndSingleClaim(){
        String player=new String("player"),level=new String("level"),pos=new String("block");
        var r=new HarvestDropReceipt<>(player,level,pos);
        assertFalse(r.claim(new String("player"),level,pos));
        assertFalse(r.claim(player,new String("level"),pos));
        assertFalse(r.claim(player,level,"other"));
        assertFalse(r.claim(null,level,pos));
        assertFalse(r.claim(player,null,pos));
        assertFalse(r.claim(player,level,null));
        assertTrue(r.claim(player,level,new String("block")));
        assertFalse(r.claim(player,level,pos));
        var second=new HarvestDropReceipt<>(player,level,pos);
        assertTrue(second.claim(player,level,pos));
        assertFalse(second.claim(player,level,pos));
        assertThrows(NullPointerException.class,()->new HarvestDropReceipt<>(null,level,pos));
        assertThrows(NullPointerException.class,()->new HarvestDropReceipt<>(player,null,pos));
        assertThrows(NullPointerException.class,()->new HarvestDropReceipt<>(player,level,null));
    }
    private static void effect(String json){
        PathJson.read("test:fluid",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0],\"skills\":[{\"id\":\"test:skill\",\"effects\":["+json+"]}]}").getAsJsonObject());
    }
    @Test void breathingIsAnExplicitFluidTagEntitlement(){
        String json="""
            {"type":"fluid_breathing","target":"#minecraft:lava"}
            """;
        assertDoesNotThrow(()->effect(json));
        assertDoesNotThrow(()->effect(json.replace("lava","water")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("#minecraft:lava","minecraft:lava")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("#minecraft:lava","*")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("#minecraft:lava","")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("\"type\":","\"per_rank\":1,\"type\":")));
    }
    @Test void routingNeedsAnExplicitSelectorAndNoNumericContribution(){
        String json="""
            {"type":"harvest_to_inventory","target":"*"}
            """;
        assertDoesNotThrow(()->effect(json));
        assertDoesNotThrow(()->effect(json.replace("*","#c:ores")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("*","")));
        assertThrows(IllegalArgumentException.class,()->effect(json.replace("\"type\":","\"per_rank\":1,\"type\":")));
    }
}
