package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EquipmentProjectionMigrationTest {
    private static Definition.Effect parse(String fx){
        return PathJson.read("fixture:equipment",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject()).skills().getFirst().effects().getFirst();
    }
    @Test void attributeRankValuesCapsAndOccurrenceIdentity(){
        var e=parse("{\"type\":\"attribute\",\"attribute\":\"minecraft:generic.max_health\",\"rank_values\":[4,10],\"params\":{\"max_contribution\":8}}");
        var c=AttributeProjectionPolicy.Config.decode(e.atRank(2));
        assertEquals(8,c.contribution("path/skill/0",2).amount());
        assertNotEquals(c.contribution("path/skill/0",2),c.contribution("path/skill/1",2));
        var negative=AttributeProjectionPolicy.Config.decode(parse("{\"type\":\"attribute\",\"attribute\":\"minecraft:generic.max_health\",\"per_rank\":-4,\"params\":{\"max_contribution\":1}}"));
        assertEquals(-8,negative.contribution("fixture",2).amount());
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"attribute\"}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"attribute\",\"attribute\":\"minecraft:generic.max_health\",\"params\":{\"max_contribution\":-1}}"));
    }
    @Test void reconciliationRemovesOnlyStaleOwnedOccurrences(){
        var previous=new LinkedHashMap<>(Map.of("keep","attack","lost","armor","move","speed","zero","health"));
        var desired=Map.of("keep","attack","move","armor","zero","health","new","speed");
        assertEquals(Map.of("lost","armor","move","speed"),AttributeProjectionPolicy.stale(previous,desired));
        assertFalse(AttributeProjectionPolicy.changed(4,"add",4,"add"));
        assertTrue(AttributeProjectionPolicy.changed(4,"add",5,"add"));
        assertTrue(AttributeProjectionPolicy.changed(4,"add",4,"multiply"));
        assertFalse(AttributeProjectionPolicy.changed(0.0,"add",-0.0,"add"));
        assertEquals(4,previous.size());assertEquals(4,desired.size());
    }
    @Test void healthFamilyRemainsSeparateAndDoesNotRefill(){
        String path=HealthModifierPolicy.path("fixture/path/skill/0");
        assertEquals("skill_health/fixture/path/skill/0",path);
        assertTrue(HealthModifierPolicy.owns("tyr_progression",path));
        assertFalse(HealthModifierPolicy.owns("other",path));
        assertFalse(HealthModifierPolicy.owns("tyr_progression","fixture/path/skill/0"));
        assertEquals(12f,HealthModifierPolicy.clamp(12,40));
        assertEquals(20f,HealthModifierPolicy.clamp(40,20));
    }
    @Test void gearCadenceFloorCapAndSchema(){
        var c=EquipmentPolicy.Durability.decode(parse("{\"type\":\"gear_durability\",\"per_rank\":1.75,\"params\":{\"slot\":\"armor\",\"action\":\"repair\"}}"));
        assertEquals(EquipmentPolicy.Slot.ARMOR,c.slot());assertTrue(c.repair());
        assertEquals(3,c.amount(20,2));assertEquals(0,c.amount(19,2));assertEquals(64,c.amount(20,100));
        assertEquals(0,c.repairedDamage(2,3));assertEquals(5,c.repairedDamage(8,3));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"gear_durability\",\"per_rank\":65}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"gear_durability\",\"params\":{\"slot\":\"bag\"}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"gear_durability\",\"params\":{\"interval_ticks\":0}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"gear_durability\",\"rank_values\":[1,2]}"));
    }
    @Test void harvestTierAndMiningSettlementPreserveCapsAndNoOp(){
        var tier=EquipmentPolicy.HarvestTier.decode(parse("{\"type\":\"harvest_tier\",\"tier\":3}"));
        assertFalse(tier.permits(2,3));assertTrue(tier.permits(3,3));assertFalse(tier.permits(5,4));assertFalse(tier.permits(3,-1));
        var speed=EquipmentPolicy.MiningSpeed.decode(parse("{\"type\":\"break_speed\",\"rank_values\":[0.5,1.5]}").atRank(2));
        var settlement=new EquipmentPolicy.MiningSettlement();
        assertFalse(settlement.changes());assertEquals(200000f,settlement.speed(200000));
        settlement.contribute(speed.contribution(2));settlement.contribute(.5);assertEquals(30f,settlement.speed(10));
        assertEquals(100000f,settlement.speed(100000));
        settlement.contribute(-4);assertEquals(0f,settlement.speed(10));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"harvest_tier\",\"rank_values\":[1,2]}"));
    }
}
