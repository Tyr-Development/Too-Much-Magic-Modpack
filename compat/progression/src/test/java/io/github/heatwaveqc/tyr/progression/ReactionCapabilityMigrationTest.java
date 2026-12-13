package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.*;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ReactionCapabilityMigrationTest {
    private static Definition.Effect parse(String type,String fields){
        var source="""
            {"schema":1,"rank_xp":[0,10],"skills":[{"id":"fixture:reaction","max_rank":2,
            "effects":[{"type":"%s"%s}]}]}
            """.formatted(type,fields);
        return PathJson.read("fixture:path",JsonParser.parseString(source).getAsJsonObject())
            .skills().getFirst().effects().getFirst();
    }
    @Test void nativeAdaptersBindWithoutMinecraft(){
        for(String id:List.of("blink","catch_arrows","lava_protection","creeper_peace","faction_neutrality"))
            assertEquals(id,parse(id,"").type());
        assertEquals("detection_range",parse("detection_range",",\"target\":\"#minecraft:undead\"").type());
    }
    @Test void blinkConfigurationAndCooldownRetainLegacySemantics(){
        var p=BlinkPolicy.decode(parse("blink",""));
        assertEquals(16,p.range());assertEquals(40,p.cooldown());
        assertTrue(p.coolingDown(100,"140"));assertFalse(p.coolingDown(100,"141"));
        assertFalse(p.coolingDown(140,"140"));assertFalse(p.coolingDown(100,"bad"));
        var clamped=BlinkPolicy.decode(parse("blink",",\"params\":{\"range\":100,\"cooldown_ticks\":0}"));
        assertEquals(32,clamped.range());assertEquals(1,clamped.cooldown());
        assertEquals(16,BlinkPolicy.decode(parse("blink",",\"params\":{\"range\":\"bad\"}")).range());
    }
    @Test void physicalReactionAndLavaPolicy(){
        assertTrue(ReactionPolicy.aimed(.5));assertFalse(ReactionPolicy.aimed(.499));
        assertEquals(5f,ReactionPolicy.lavaAmount(10,true,false));
        assertEquals(10f,ReactionPolicy.lavaAmount(10,true,true));
        assertEquals(10f,ReactionPolicy.lavaAmount(10,false,false));
    }
    @Test void detectionSchemaAndRankSchedules(){
        assertThrows(IllegalArgumentException.class,()->parse("detection_range",""));
        assertThrows(IllegalArgumentException.class,()->parse("detection_range",",\"target\":\"*\""));
        String fields=",\"target\":\"#minecraft:undead\"";
        assertThrows(IllegalArgumentException.class,()->parse("detection_range",fields+",\"per_rank\":0.96"));
        assertThrows(IllegalArgumentException.class,()->parse("detection_range",fields+",\"weapon\":\"minecraft:stick\""));
        assertThrows(IllegalArgumentException.class,()->parse("detection_range",fields+",\"params\":{\"native_range\":\"yes\"}"));
        var e=parse("detection_range",fields+",\"rank_values\":[0.2,0.6]");
        assertEquals(.3,DetectionPolicy.decode(e.atRank(2)).perRank(),1e-12);
    }
    @Test void detectionSettlesMultiplicativeLimitsAndNativeReference(){
        var c=new DetectionPolicy.Contributions();
        assertEquals(Double.POSITIVE_INFINITY,c.limit(20));
        c.add(new DetectionPolicy("x",.2,16,false,false),1);
        c.add(new DetectionPolicy("x",.25,32,false,false),2);
        assertEquals(12.8,c.limit(20),1e-12);
        c.add(new DetectionPolicy("x",.3,16,true,true),2);
        assertTrue(c.usesNativeRange());assertEquals(8,c.limit(20),1e-12);
        assertEquals(12.8,c.limit(Double.NaN),1e-12);
        c.add(new DetectionPolicy("x",.95,16,true,false),2);
        assertEquals(2,c.limit(20));
    }
    @Test void retaliationExpiryLastAggressorAndCleanup(){
        var h=new RetaliationHistory();var mob=UUID.randomUUID();var a=UUID.randomUUID();var b=UUID.randomUUID();
        h.record(mob,a,100);assertTrue(h.recent(mob,a,700));assertFalse(h.recent(mob,a,701));
        h.record(mob,b,200);assertFalse(h.recent(mob,a,200));assertTrue(h.recent(mob,b,800));
        h.expire(800);assertTrue(h.recent(mob,b,800));h.expire(801);assertFalse(h.recent(mob,b,800));
        h.record(mob,a,900);h.forget(a);assertFalse(h.recent(mob,a,900));
        h.record(mob,b,1000);h.clear();assertFalse(h.recent(mob,b,1000));
    }
}
