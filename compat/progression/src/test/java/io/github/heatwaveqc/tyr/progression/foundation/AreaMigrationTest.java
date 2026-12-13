package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AreaMigrationTest {
    private static Definition.Effect parse(String fx){
        return PathJson.read("fixture:area",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject()).skills().getFirst().effects().getFirst();
    }
    @Test void schemasAndRankValues(){
        var magnet=AreaPolicy.Magnet.decode(parse("{\"type\":\"magnet\",\"per_rank\":2,\"params\":{\"move_xp\":true}}"));
        assertEquals(4,magnet.radius(2));assertTrue(magnet.moveXp());assertEquals(16,magnet.schedule().maxTargets());
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"magnet\",\"per_rank\":0.01}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"status_pulse\",\"params\":{\"effect\":\"minecraft:speed\",\"scope\":\"quarry\"},\"target\":\"test:mob\"}"));
        var pulse=AreaPolicy.Pulse.decode(parse("{\"type\":\"status_pulse\",\"params\":{\"effect\":\"minecraft:speed\"}}"));
        assertEquals(AreaPolicy.Scope.SELF,pulse.scope());
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"status_pulse\",\"rank_values\":[1,2],\"params\":{\"effect\":\"minecraft:speed\"}}"));
        var mark=AreaPolicy.Mark.decode(parse("{\"type\":\"quarry_mark\",\"target\":\"test:mob\",\"rank_values\":[4,8]}").atRank(2));
        assertEquals(8,mark.radius(2));assertTrue(mark.aimed(1,4,.985));assertFalse(mark.aimed(4,4,1));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"quarry_mark\",\"target\":\"test:mob\",\"params\":{\"max_targets\":33}}"));
        for(String type:List.of("area_pull","landing_shockwave")){
            var motion=AreaPolicy.Motion.decode(parse("{\"type\":\""+type+"\",\"target\":\"test:mob\",\"per_rank\":1}"));
            assertEquals(2,motion.force(2));assertEquals(.5,motion.strength(1.5,2,true));
            assertEquals(0,motion.strength(.5,2,true));assertEquals(2,motion.strength(.5,2,false));
            assertTrue(motion.landingEligible(3));assertFalse(motion.landingEligible(2.99f));
            assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\""+type+"\",\"target\":\"*\",\"per_rank\":1}"));
        }
    }
    @Test void periodicRotationAndEmptyQueriesConsumeOperations(){
        var seen=new ArrayList<String>();var ops=new ArrayList<AreaScheduler.Operation>();
        for(String id:List.of("e","c","a","d","b"))ops.add(new AreaScheduler.Operation(id,5,8,limit->{seen.add(id);return 0;}));
        assertEquals(new AreaScheduler.Settlement(4,0),AreaScheduler.periodic(5,ops));
        assertEquals(List.of("b","c","d","e"),seen);
        seen.clear();assertEquals(new AreaScheduler.Settlement(4,0),AreaScheduler.periodic(10,ops));
        assertEquals(List.of("c","d","e","a"),seen);
        seen.clear();assertEquals(new AreaScheduler.Settlement(0,0),AreaScheduler.periodic(11,ops));assertTrue(seen.isEmpty());
    }
    @Test void targetBudgetChargesReturnedCountsAndClampsNextQuery(){
        var limits=new ArrayList<Integer>();
        var ops=List.of(new AreaScheduler.Operation("a",5,24,n->{limits.add(n);return n;}),
            new AreaScheduler.Operation("b",5,24,n->{limits.add(n);return n;}),
            new AreaScheduler.Operation("c",5,24,n->{throw new AssertionError("budget exhausted");}));
        assertEquals(new AreaScheduler.Settlement(2,32),AreaScheduler.periodic(0,ops));
        assertEquals(List.of(24,8),limits);
        assertThrows(IllegalStateException.class,()->AreaScheduler.periodic(0,List.of(new AreaScheduler.Operation("bad",5,1,n->2))));
        var round=new AreaScheduler.Operation("round",21,1,n->1);
        assertEquals(new AreaScheduler.Settlement(0,0),AreaScheduler.periodic(20,List.of(round)));
        assertEquals(new AreaScheduler.Settlement(1,1),AreaScheduler.periodic(25,List.of(round)));
    }
    @Test void landingUsesSeparateOrdered16TargetBudget(){
        var seen=new ArrayList<String>();var ops=new ArrayList<AreaScheduler.Operation>();
        for(String id:List.of("z","a","b","c","d","e"))ops.add(new AreaScheduler.Operation(id,200,4,n->{seen.add(id);return id.equals("e")?n:0;}));
        assertEquals(new AreaScheduler.Settlement(6,4),AreaScheduler.landing(ops));
        assertEquals(List.of("z","a","b","c","d","e"),seen);
        var limits=new ArrayList<Integer>();
        assertEquals(new AreaScheduler.Settlement(2,16),AreaScheduler.landing(List.of(
            new AreaScheduler.Operation("z",20,12,n->{limits.add(n);return n;}),
            new AreaScheduler.Operation("a",20,12,n->{limits.add(n);return n;}))));
        assertEquals(List.of(12,4),limits);
    }
    @Test void providerGuardsFailClosedAndShortCircuit(){
        var guards=new ProtectionGuards<String,String>();var seen=new ArrayList<String>();
        assertTrue(guards.allowed("owner","target"));
        guards.register((p,t)->{seen.add("first");return true;});
        guards.register((p,t)->{seen.add("veto");return false;});
        guards.register((p,t)->{seen.add("never");return true;});
        assertFalse(guards.allowed("owner","target"));assertEquals(List.of("first","veto"),seen);
        var exception=new ProtectionGuards<String,String>();exception.register((p,t)->{throw new IllegalStateException("provider unavailable");});
        assertFalse(exception.allowed("owner","target"));
        var linkage=new ProtectionGuards<String,String>();linkage.register((p,t)->{throw new NoClassDefFoundError("provider unavailable");});
        assertFalse(linkage.allowed("owner","target"));
    }
}
