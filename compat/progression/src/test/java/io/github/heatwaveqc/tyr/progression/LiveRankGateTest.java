package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.LiveRankGate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LiveRankGateTest {
    private static final List<Condition<Double>> GATES=List.of(10,25,40,50,60).stream()
        .<Condition<Double>>map(n->growth->growth==null||!Double.isFinite(growth)
            ?Condition.Result.UNAVAILABLE:growth>=n?Condition.Result.PASS:Condition.Result.FAIL).toList();
    @Test void allGrowthBoundariesAndOwnedCap(){
        double[] values={0,9.99,10,24.99,25,39.99,40,49.99,50,59.99,60,100};
        int[] expected={0,0,1,1,2,2,3,3,4,4,5,5};
        for(int i=0;i<values.length;i++)assertEquals(expected[i],LiveRankGate.prefix(GATES,values[i],5));
        assertEquals(2,LiveRankGate.prefix(GATES,60.0,2));
        assertEquals(0,LiveRankGate.prefix(GATES,60.0,0));
    }
    @Test void shrinkAndRegrowKeepPaidRanksAndDoNotAllowEarlyBuy(){
        int owned=5;
        assertEquals(2,LiveRankGate.prefix(GATES,25.0,owned));
        assertEquals(184,92*LiveRankGate.prefix(GATES,25.0,owned));
        assertEquals(460,92*LiveRankGate.prefix(GATES,60.0,owned));
        assertFalse(LiveRankGate.canPurchase(GATES,60.0,owned));
        assertFalse(LiveRankGate.canPurchase(GATES,39.99,2));
        assertTrue(LiveRankGate.canPurchase(GATES,40.0,2));
        assertFalse(LiveRankGate.canPurchase(GATES,9.0,1));
    }
    @Test void unavailableAndNonContiguousConditionsFailClosed(){
        assertEquals(0,LiveRankGate.prefix(GATES,null,5));
        assertFalse(LiveRankGate.canPurchase(GATES,Double.NaN,0));
        List<Condition<Integer>> gap=List.of(n->Condition.Result.PASS,n->Condition.Result.FAIL,n->Condition.Result.PASS);
        assertEquals(1,LiveRankGate.prefix(gap,1,3));
        assertFalse(LiveRankGate.canPurchase(gap,1,2));
        List<Condition<Integer>> broken=List.of(n->{throw new IllegalStateException();});
        assertEquals(0,LiveRankGate.prefix(broken,1,1));
    }
    private static void parse(String node){
        PathJson.read("test:rank",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0],\"skills\":["+node+"]}").getAsJsonObject());
    }
    @Test void passiveAttributeScheduleSchema(){
        String node="""
            {"id":"test:vitality","max_rank":2,"live_rank_when":[{"type":"always"},{"type":"always"}],
             "effects":[{"type":"attribute","attribute":"minecraft:generic.max_health","operation":"add_value","per_rank":92}]}
            """;
        assertDoesNotThrow(()->parse(node));
        assertThrows(IllegalArgumentException.class,()->parse(node.replace("\"max_rank\":2","\"max_rank\":3")));
        assertThrows(IllegalArgumentException.class,()->parse(node.replace("{\"type\":\"always\"}","null")));
        assertThrows(IllegalArgumentException.class,()->parse(node.replace("\"type\":\"always\"","\"type\":\"\"")));
        assertThrows(IllegalArgumentException.class,()->parse(node.replace("\"type\":\"attribute\"","\"type\":\"heal_on_kill\"")));
        assertThrows(IllegalArgumentException.class,()->parse(node.replace("\"max_rank\":2","\"max_rank\":2,\"auto_ranks\":[1,2]")));
    }
}
