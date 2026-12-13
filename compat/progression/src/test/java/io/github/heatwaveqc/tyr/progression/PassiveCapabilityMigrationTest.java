package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.*;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class PassiveCapabilityMigrationTest {
    private static Definition.Effect parse(String type,String fields){
        var json="""
            {"schema":1,"rank_xp":[0,10],"skills":[{"id":"fixture:passive","max_rank":2,
            "effects":[{"type":"%s"%s}]}]}
            """.formatted(type,fields);
        return PathJson.read("fixture:path",JsonParser.parseString(json).getAsJsonObject())
            .skills().getFirst().effects().getFirst();
    }

    @Test void purificationSchemaAndPolicy(){
        var defaults=PurificationPolicy.decode(parse("purification",""));
        assertTrue(defaults.due(10));assertFalse(defaults.due(9));
        var policy=PurificationPolicy.decode(parse("purification",",\"params\":{\"interval_ticks\":5,\"exclude_effects\":\"minecraft:poison,minecraft:poison\"}"));
        assertEquals(1,policy.excluded().size());
        assertTrue(policy.due(5));assertFalse(policy.due(4));
        assertTrue(policy.removes("minecraft:wither",true,false));
        assertFalse(policy.removes("minecraft:poison",true,false));
        assertFalse(policy.removes("minecraft:blindness",true,true));
        assertFalse(policy.removes("minecraft:speed",false,false));
        assertFalse(policy.removes("",true,false));
        for(String invalid:List.of("0","1201","1.5"))
            assertThrows(IllegalArgumentException.class,()->parse("purification",",\"params\":{\"interval_ticks\":\""+invalid+"\"}"));
        assertThrows(IllegalArgumentException.class,()->parse("purification",",\"params\":{\"exclude_effects\":\"minecraft:poison,\"}"));
    }

    @Test void waterWalkingGuardsAndLift(){
        parse("water_walk","");
        for(int bits=0;bits<16;bits++)
            assertEquals(bits==0,WaterWalkingPolicy.allowed((bits&1)!=0,(bits&2)!=0,(bits&4)!=0,(bits&8)!=0));
        assertTrue(WaterWalkingPolicy.lift(-1));assertTrue(WaterWalkingPolicy.lift(.079));
        assertFalse(WaterWalkingPolicy.lift(.08));assertFalse(WaterWalkingPolicy.lift(1));
        assertEquals(.08,WaterWalkingPolicy.MIN_VERTICAL);
    }

    @Test void hungerSchemaRankSchedulesAndFormerBounds(){
        parse("hunger_discipline","");
        assertEquals(.95,HungerEfficiencyPolicy.decode(parse("hunger_efficiency",",\"per_rank\":0.95")).perRank());
        assertThrows(IllegalArgumentException.class,()->parse("hunger_efficiency",",\"per_rank\":0.951"));
        assertThrows(IllegalArgumentException.class,()->parse("hunger_efficiency",",\"per_rank\":-0.01"));
        assertThrows(IllegalArgumentException.class,()->parse("hunger_efficiency",",\"weapon\":\"minecraft:stick\""));
        var ranked=parse("hunger_efficiency",",\"rank_values\":[0.2,0.6]");
        assertEquals(.2,HungerEfficiencyPolicy.decode(ranked.atRank(1)).perRank(),1e-12);
        assertEquals(.3,HungerEfficiencyPolicy.decode(ranked.atRank(2)).perRank(),1e-12);
        assertThrows(IllegalArgumentException.class,()->parse("hunger_efficiency",",\"rank_values\":[0.2,2.0]"));
        assertThrows(IllegalArgumentException.class,()->parse("hunger_discipline",",\"rank_values\":[0.2,0.6]"));
    }

    private static HungerExhaustion.Contributions contributions(boolean nativeDiscipline,double rate){
        var c=new HungerExhaustion.Contributions();
        if(nativeDiscipline){c.discipline();c.discipline();}
        c.addEfficiency(rate,1);
        return c;
    }

    @Test void hungerAggregateMatchesOriginalFormula(){
        for(boolean nativeDiscipline:List.of(false,true))for(double rate:List.of(0.0,.1,.8,.95,1.0,2.0)){
            var c=contributions(nativeDiscipline,rate);
            assertEquals((nativeDiscipline?.5:1)*Math.max(.05,1-rate),c.scale(),1e-12);
        }
        var c=new HungerExhaustion.Contributions();
        c.discipline();c.addEfficiency(.1,2);c.addEfficiency(.15,2);
        assertEquals(.25,c.scale(),1e-12);
    }

    @Test void exhaustionSettlementIsPerPlayerAndPreservesBaselineAndCleanup(){
        var state=new HungerExhaustion();
        var one=UUID.randomUUID();var two=UUID.randomUUID();
        var noSkill=contributions(false,0);var half=contributions(true,0);
        assertTrue(state.observe(one,1,false,()->noSkill).isEmpty());
        assertTrue(state.observe(two,2,false,()->half).isEmpty());
        assertEquals(1.5f,state.observe(one,2,false,()->half).orElseThrow().floatValue());
        assertEquals(2.5f,state.observe(two,3,false,()->half).orElseThrow().floatValue());
        assertEquals(2.0f,state.observe(one,2.5f,false,()->half).orElseThrow().floatValue());
        assertTrue(state.observe(one,.1f,false,()->half).isEmpty()); // vanilla consumed exhaustion
        assertTrue(state.observe(one,1,true,()->{throw new AssertionError("creative must not resolve contributions");}).isEmpty());
        assertEquals(1.5f,state.observe(one,2,false,()->half).orElseThrow().floatValue());
        state.forget(one);assertTrue(state.observe(one,3,false,()->half).isEmpty());
        assertEquals(3.0f,state.observe(two,3.5f,false,()->half).orElseThrow().floatValue());
        state.clear();assertTrue(state.observe(two,4,false,()->half).isEmpty());
    }
}
