package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ReactiveMigrationTest {
    private static Definition.Effect parse(String fx){
        return PathJson.read("fixture:reactive",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject()).skills().getFirst().effects().getFirst();
    }
    @Test void statusSchemasAndLeases(){
        var s=ReactivePolicy.Status.hit(parse("{\"type\":\"status_on_hit\",\"per_rank\":0.4,\"weapon\":\"minecraft:stick\",\"params\":{\"effect\":\"minecraft:poison\",\"chance\":0.5,\"amplifier\":2,\"duration_ticks\":80}}"));
        assertEquals(.4,s.chance(2),1e-12);
        assertFalse(s.status().replace(3,10));assertFalse(s.status().replace(2,80));assertFalse(s.status().replace(2,81));
        assertTrue(s.status().replace(2,79));assertTrue(s.status().replace(1,200));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"status_on_hit\",\"params\":{\"effect\":\"bad\"}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"status_on_hurt\",\"weapon\":\"minecraft:stick\",\"params\":{\"effect\":\"minecraft:poison\"}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"status_on_hurt\",\"params\":{\"effect\":\"minecraft:poison\",\"recipient\":\"other\"}}"));
        var hurt=ReactivePolicy.Hurt.decode(parse("{\"type\":\"status_on_hurt\",\"params\":{\"effect\":\"minecraft:poison\",\"recipient\":\"attacker\"}}"));
        assertFalse(hurt.self());
    }
    @Test void thresholdsCrossOnce(){
        var c=ReactivePolicy.Threshold.decode(parse("{\"type\":\"health_threshold_status\",\"params\":{\"effect\":\"minecraft:speed\",\"threshold\":0.3}}"));
        assertTrue(c.crossed(6,20,2));assertFalse(c.crossed(5,20,1));assertFalse(c.crossed(7,20,2));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"health_threshold_status\",\"params\":{\"effect\":\"minecraft:speed\",\"threshold\":1}}"));
    }
    @Test void healBasesAndCapsRetainLegacyRules(){
        var hit=ReactivePolicy.Heal.decode(parse("{\"type\":\"heal_on_hit\",\"rank_values\":[0.1,0.4]}").atRank(2),false);
        assertEquals(4,hit.healing(2,100,10),1e-12);
        var kill=ReactivePolicy.Heal.decode(parse("{\"type\":\"heal_on_kill\",\"per_rank\":0.5}"),true);
        assertEquals(20,kill.healing(2,100,0));
        var flat=ReactivePolicy.Heal.decode(parse("{\"type\":\"heal_on_hit\",\"per_rank\":50,\"params\":{\"basis\":\"flat\",\"max_heal\":80}}"),false);
        assertEquals(80,flat.healing(2,100,0));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"heal_on_kill\",\"params\":{\"basis\":\"damage\"}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"heal_on_hit\",\"per_rank\":1.01}"));
    }
    @Test void counterKeepsHistoricalCooldownDefaultAndDamageCap(){
        var c=ReactivePolicy.Counter.decode(parse("{\"type\":\"counter_attack\",\"per_rank\":20}"));
        assertEquals(0,c.proc().cooldown().ticks());assertEquals(20f,c.damage(2));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"counter_attack\",\"params\":{\"cooldown_ticks\":0}}"));
        var explicit=ReactivePolicy.Counter.decode(parse("{\"type\":\"counter_attack\",\"params\":{\"cooldown_ticks\":40,\"persistent_cooldown\":true}}"));
        assertEquals(40,explicit.proc().cooldown().ticks());assertTrue(explicit.proc().cooldown().persistent());
    }
    private record Active(String id,Definition.Effect effect,int rank) implements CapabilityRegistry.RankedEffect{}
    private static CapabilityRegistry.Capability<String,String> fixture(){
        return new CapabilityRegistry.Capability<>(){
            public String decode(Definition.Effect e){return e.type();}
            public String bind(String c){return c;}
        };
    }
    @Test void sharedBindingParticipatesInMultipleRoutesWithoutDoubleDispatchOrReordering(){
        var registry=new CapabilityRegistry<String>(id->false,e->{});
        registry.registerBuiltin("streak",fixture(),"incoming",CapabilityRegistry.Multiplicity.EACH,"post_hit");
        registry.registerBuiltin("heal",fixture(),"post_hit",CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("status",fixture(),"post_hit",CapabilityRegistry.Multiplicity.EACH);
        assertThrows(IllegalArgumentException.class,()->registry.registerBuiltin("bad",fixture(),"incoming",CapabilityRegistry.Multiplicity.EACH,"incoming"));
        var candidate=registry.beginCompilation();
        var path=PathJson.read("fixture:path",JsonParser.parseString("""
            {"schema":1,"rank_xp":[0],"skills":[{"id":"fixture:skill","effects":[{"type":"heal"},{"type":"streak"},{"type":"status"},{"type":"streak"}]}]}
            """).getAsJsonObject(),candidate);
        var compiled=candidate.finish();assertEquals(3,compiled.size());
        assertEquals(Set.of("incoming","post_hit"),compiled.routesOfType("streak"));
        var index=EffectIndex.buildMulti(Map.of(path.id(),path),compiled::routesOfType);
        var events=new ArrayList<String>();
        for(String route:List.of("incoming","post_hit")){
            var active=index.route(route).stream().flatMap(g->g.effects().stream()).map(e->new Active(e.id(),e.effect(),1)).toList();
            compiled.dispatchLocated(route,active,(handler,a)->events.add(route+":"+handler+":"+a.id().substring(a.id().lastIndexOf('/')+1)));
        }
        assertEquals(List.of("incoming:streak:1","incoming:streak:3","post_hit:heal:0","post_hit:streak:1","post_hit:status:2","post_hit:streak:3"),events);
    }
}
