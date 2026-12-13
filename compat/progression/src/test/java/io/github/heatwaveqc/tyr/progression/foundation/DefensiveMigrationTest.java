package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DefensiveMigrationTest {
    private static Definition.Effect parse(String fx){
        return PathJson.read("fixture:defense",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject()).skills().getFirst().effects().getFirst();
    }
    @Test void defensiveSchemaAndRankValidation(){
        var d=DefensivePolicy.Deflection.decode(parse("{\"type\":\"projectile_deflection\",\"per_rank\":0.2,\"params\":{\"chance\":0.5}}"));
        assertEquals(.2,d.chance(2),1e-12);
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"projectile_deflection\",\"per_rank\":1.01}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"projectile_deflection\",\"params\":{\"min_front_cosine\":1.1}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"melee_reflection\",\"target\":\"*\"}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"melee_reflection\",\"target\":\"test:mob\",\"params\":{\"persistent_cooldown\":\"bad\"}}"));
        var r=DefensivePolicy.Reflection.decode(parse("{\"type\":\"melee_reflection\",\"target\":\"test:mob\",\"rank_values\":[0.5,1.5]}").atRank(2));
        assertEquals(.75,r.chance(2));assertEquals(20f,r.damage(100));
    }
    @Test void regenerationRoundsCadenceAndRetainsDamageWindow(){
        var r=DefensivePolicy.Regeneration.decode(parse("{\"type\":\"delayed_regeneration\",\"per_rank\":2,\"params\":{\"interval_ticks\":21,\"after_damage_ticks\":80}}"));
        assertEquals(4,r.healing(25,100,20,2));assertEquals(0,r.healing(20,100,20,2));
        assertEquals(0,r.healing(25,99,20,2));assertEquals(4,r.healing(25,100,101,2));
        assertEquals(4,r.healing(25,100,-1,2));assertEquals(20,r.healing(25,100,-1,50));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"delayed_regeneration\",\"params\":{\"interval_ticks\":19}}"));
    }
    @Test void cooldownIdentityAndLifecycle(){
        var h=new ProcCooldownHistory();var p=UUID.randomUUID();var other=UUID.randomUUID();
        String a="a/skill/0",b="a/skill/1";
        assertNotEquals(ProcPolicy.savedKey(a),ProcPolicy.savedKey(b));
        assertEquals("tyr_progression:proc/"+UUID.nameUUIDFromBytes(a.getBytes(java.nio.charset.StandardCharsets.UTF_8)),ProcPolicy.savedKey(a));
        h.observe(p,100).put(a,140L);
        assertEquals(140L,h.observe(p,100).get(a));assertNull(h.observe(p,100).get(b));assertNull(h.observe(other,100).get(a));
        assertTrue(ProcPolicy.coolingDown(100,140,40));assertFalse(ProcPolicy.coolingDown(99,140,40));assertFalse(ProcPolicy.coolingDown(140,140,40));
        h.forget(p);assertTrue(h.observe(p,100).isEmpty());
        h.observe(other,100).put(b,200L);h.clear();assertTrue(h.observe(other,100).isEmpty());
    }
    private record Active(String id,Definition.Effect effect,int rank) implements CapabilityRegistry.RankedEffect{}
    @Test void locatedDispatchPreservesDistinctOccurrencesWithIdenticalBindings(){
        var reg=new CapabilityRegistry<String>(type->false,e->{});
        reg.register("fixture:proc","bound");
        var effect=new Definition.Effect("fixture:proc","","add_value","","","",1,0,false,false,Map.of());
        var candidate=reg.beginCompilation();candidate.validate(effect);
        var compiled=candidate.finish();assertEquals(1,compiled.size());
        var seen=new ArrayList<String>();
        compiled.dispatchLocated(CapabilityRegistry.DEFAULT_ROUTE,List.of(new Active("one",effect,1),new Active("two",effect,2)),
            (handler,active)->seen.add(handler+":"+active.id()+":"+active.rank()));
        assertEquals(List.of("bound:one:1","bound:two:2"),seen);
    }
}
