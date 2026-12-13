package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class OffensiveMigrationTest {
    private static Definition.Effect parse(String fx){
        return PathJson.read("fixture:offense",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject()).skills().getFirst().effects().getFirst();
    }
    @Test void compileSchemasAndRankValues(){
        var c=OffensivePolicy.Critical.decode(parse("{\"type\":\"critical_hit\",\"per_rank\":0.2,\"weapon\":\"minecraft:iron_sword\",\"params\":{\"chance\":0.5,\"multiplier\":3}}"));
        assertEquals(.2,c.chance(2),1e-12);assertEquals(3,c.multiplier());
        var l=OffensivePolicy.LowHealth.decode(parse("{\"type\":\"damage_at_low_health\",\"rank_values\":[0.2,0.6]}").atRank(2));
        assertEquals(1.6,l.multiplier(.3,2),1e-12);assertEquals(1,l.multiplier(.30001,2));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"critical_hit\",\"per_rank\":1.01}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"critical_hit\",\"params\":{\"multiplier\":6}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"damage_at_low_health\",\"params\":{\"delivery\":\"bad\"}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"backstab\",\"params\":{\"min_rear_cosine\":1.1}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"hit_streak\",\"target\":\"*\"}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"hit_streak\",\"target\":\"test:mob\",\"params\":{\"max_stacks\":21}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"critical_hit\",\"params\":{\"native_attack\":\"invalid\"}}"));
    }
    @Test void legacyBackstabAndStreakMultiplier(){
        var b=OffensivePolicy.Backstab.decode(parse("{\"type\":\"backstab\",\"per_rank\":0.5}"));
        assertEquals(2,b.multiplier(true,-1,0,1,0,2));
        assertEquals(1,b.multiplier(true,1,0,1,0,2));
        assertEquals(1,b.multiplier(false,-1,0,1,0,2));
        assertEquals(1,b.multiplier(true,0,0,1,0,2));
        var s=OffensivePolicy.HitStreak.decode(parse("{\"type\":\"hit_streak\",\"target\":\"test:mob\",\"per_rank\":0.5}"));
        assertEquals(1,s.multiplier(2,0));assertEquals(3,s.multiplier(2,2));assertEquals(6,s.multiplier(2,10));
    }
    @Test void damageSettlementPreservesCombinedCapAndNoOp(){
        var s=new OffensivePolicy.DamageSettlement();
        assertFalse(s.changes());assertEquals(2000000f,s.amount(2000000));
        s.contribute(2);s.contribute(1.5);assertEquals(30f,s.amount(10));
        s.contribute(5);assertEquals(100f,s.amount(10));assertEquals(1000000f,s.amount(200000));
    }
    @Test void streaksReadBeforeCreditAndExpireWithTargetDimensionAndOwnerIsolation(){
        var h=new HitStreakHistory();var p=UUID.randomUUID();var other=UUID.randomUUID();var a=UUID.randomUUID();var b=UUID.randomUUID();
        var same=new OffensivePolicy.HitStreak(.5,3,100,true);var any=new OffensivePolicy.HitStreak(.5,3,100,false);
        assertEquals(0,h.count(p,"first",a,"overworld",0,true));
        h.credit(p,"first",a,"overworld",0,same);
        assertEquals(1,h.count(p,"first",a,"overworld",100,true));
        assertEquals(0,h.count(p,"first",a,"overworld",101,true));
        assertEquals(0,h.count(p,"first",b,"overworld",1,true));assertEquals(1,h.count(p,"first",b,"overworld",1,false));
        assertEquals(0,h.count(p,"first",a,"nether",1,true));assertEquals(0,h.count(other,"first",a,"overworld",1,true));
        assertEquals(0,h.count(p,"second",a,"overworld",1,true));
        h.credit(p,"first",a,"overworld",1,same);h.credit(p,"first",a,"overworld",2,same);h.credit(p,"first",a,"overworld",3,same);
        assertEquals(3,h.count(p,"first",a,"overworld",3,true));
        h.credit(p,"first",b,"overworld",4,same);assertEquals(1,h.count(p,"first",b,"overworld",4,true));
        h.credit(p,"first",a,"overworld",5,any);assertEquals(2,h.count(p,"first",a,"overworld",5,false));
        h.forget(p);assertEquals(0,h.count(p,"first",a,"overworld",5,false));
        h.credit(other,"first",a,"overworld",5,any);h.clear();assertEquals(0,h.count(other,"first",a,"overworld",5,false));
    }
    @Test void retainsLegacy64OccurrenceBudgetAndInclusiveExpiry(){
        var h=new HitStreakHistory();var p=UUID.randomUUID();var a=UUID.randomUUID();var c=new OffensivePolicy.HitStreak(1,5,10,true);
        for(int i=0;i<64;i++)h.credit(p,"slot"+i,a,"world",0,c);
        h.credit(p,"overflow",a,"world",10,c);assertEquals(0,h.count(p,"overflow",a,"world",10,true));
        h.credit(p,"slot0",a,"world",10,c);assertEquals(2,h.count(p,"slot0",a,"world",10,true));
        h.credit(p,"overflow",a,"world",11,c);assertEquals(1,h.count(p,"overflow",a,"world",11,true));
    }
}
