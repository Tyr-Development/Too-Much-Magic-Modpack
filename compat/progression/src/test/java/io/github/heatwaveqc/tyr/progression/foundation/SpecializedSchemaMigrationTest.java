package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SpecializedSchemaMigrationTest {
    private static Definition.Path parse(String fx){
        return PathJson.read("fixture:schemas",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject());
    }
    @Test void existingInventoryAndRankOptInsArePreserved(){
        var reg=new CapabilityRegistry<String>(id->false,e->{});
        SpecializedSchemas.registerAll(reg::registerBuiltinSchema);
        var baseline=Set.of("curio_slot_capacity","permanent_buff","tame","charm","enhanced_night_vision","otherworld_sight","otherworld_harvest","personal_elixir","lava_vision","food_efficiency","vanilla_xp_bonus","status_immunity","crop_bonus","ordinary_drop_bonus","virtual_fortune","virtual_looting","magic_cost_discount","diet_permission","lethal_rescue","experience_gain_bonus","xp_growth_reduction","breeding_cooldown","baby_growth","bonemeal_growth","attack_idle_resistance","danger_sense","stunning_strike","flying_kick","virtual_protection","soul_step","wall_climbing","feign_death","projectile_return","status_duration_reduction","beneficial_duration_bonus","virtual_unbreaking","piglin_kinship","fire_immunity","held_harvest_tier","native_harvest","tool_form","virtual_silk_touch","food_restriction","ore_practice","lava_fishing_practice","vein_mining","radial_mining","ore_sense","villager_attraction","ammo_conservation","jawr_blood_thrift","jawr_feeding_bonus","jawr_sun_resistance","jawr_blood_capacity","jawr_bat_duration","lich_soul_recovery","lich_soul_treasury","lich_soul_capacity","lich_servant_damage","lich_servant_protection","lich_rescue_heal","lich_rescue_resistance","lich_servant_capacity");
        assertTrue(MechanicalSpec.TYPES.containsAll(baseline));
        assertEquals(SpecializedSchemas.types(),MechanicalSpec.TYPES);
        var candidate=reg.beginCompilation();
        var rankSet=Set.of("food_efficiency","vanilla_xp_bonus","crop_bonus","ordinary_drop_bonus","virtual_fortune","virtual_looting","magic_cost_discount","lava_vision","experience_gain_bonus","breeding_cooldown","baby_growth","bonemeal_growth","stunning_strike","status_duration_reduction","virtual_unbreaking","vein_mining","radial_mining","ore_sense","villager_attraction","ammo_conservation","jawr_blood_thrift","jawr_feeding_bonus","jawr_sun_resistance","jawr_blood_capacity","jawr_bat_duration","lich_soul_recovery","lich_soul_treasury","lich_soul_capacity","lich_servant_damage","lich_servant_protection","lich_rescue_heal","lich_rescue_resistance","lich_servant_capacity");
        for(String id:baseline){
            assertTrue(candidate.known(id),id);assertEquals(rankSet.contains(id),candidate.supportsRankValues(id),id);
        }
        assertFalse(candidate.known("unknown_effect"));
        assertThrows(IllegalArgumentException.class,()->reg.registerBuiltinSchema("permanent_buff",false,e->{}));
    }
    @Test void schemaOnlyTypesHaveNoRuntimeBindingsOrRoutes(){
        var reg=new CapabilityRegistry<String>(id->false,e->{});
        SpecializedSchemas.registerAll(reg::registerBuiltinSchema);
        var effect=parse("{\"type\":\"jawr_blood_capacity\",\"rank_values\":[0.2,0.6]}").skills().getFirst().effects().getFirst();
        var candidate=reg.beginCompilation();
        candidate.validate(effect.atRank(1));candidate.validate(effect.atRank(2));
        var compiled=candidate.finish();
        assertTrue(compiled.isEmpty());assertTrue(compiled.routesOfType(effect.type()).isEmpty());
        assertFalse(compiled.hasRoute(CapabilityRegistry.DEFAULT_ROUTE));
        assertThrows(IllegalArgumentException.class,()->reg.beginCompilation().validate(new Definition.Effect("unknown_effect","","add_value","","","",0,0,false,false,Map.of())));
    }
    @Test void actualParserUsesRegistrationMetadataForRankAndWeaponRules(){
        assertDoesNotThrow(()->parse("{\"type\":\"jawr_blood_capacity\",\"rank_values\":[0.2,0.6]}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"jawr_blood_capacity\",\"weapon\":\"minecraft:stick\"}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"jawr_blood_capacity\",\"rank_values\":[0.2,2.1]}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"status_immunity\",\"rank_values\":[0.1,0.2],\"params\":{\"effect\":\"minecraft:poison\"}}"));
        assertDoesNotThrow(()->parse("{\"type\":\"ammo_conservation\",\"weapon\":\"minecraft:crossbow\",\"target\":\"minecraft:arrow\",\"rank_values\":[0.1,0.3]}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"hunter_specialty\",\"target\":\"minecraft:zombie\"}"));
        assertDoesNotThrow(()->parse("{\"type\":\"hunter_specialty\",\"target\":\"#fixture:undead\"}"));
    }
    @Test void integratedCurioCapacityUsesSchemaOnlyRegistration(){
        String valid="{\"type\":\"curio_slot_capacity\",\"per_rank\":1,\"params\":{\"slot\":\"spellbook\"}}";
        assertDoesNotThrow(()->parse(valid));
        assertThrows(IllegalArgumentException.class,()->parse(valid.replace("\"per_rank\":1","\"per_rank\":1.5")));
        assertThrows(IllegalArgumentException.class,()->parse(valid.replace("spellbook","bad:slot")));
        assertThrows(IllegalArgumentException.class,()->parse(valid.replace("\"per_rank\":1","\"per_rank\":65")));
        assertThrows(IllegalArgumentException.class,()->parse(valid.replace("\"per_rank\":1","\"rank_values\":[1,2]")));
    }
    @Test void schemaRegistrationExtendsParserWithoutEditingItsAllowlist(){
        var registry=new CapabilityRegistry<String>(id->false,e->{});
        registry.registerBuiltinSchema("fixture_native",true,e->{
            if(e.amountPerRank()<0||e.amountPerRank()>2)throw new IllegalArgumentException("bounded fixture");
        });
        var candidate=registry.beginCompilation();
        var json=JsonParser.parseString("""
            {"schema":1,"rank_xp":[0,10],"skills":[{"id":"fixture:skill","max_rank":2,"effects":[{"type":"fixture_native","rank_values":[1,2]}]}]}
            """).getAsJsonObject();
        var path=PathJson.read("fixture:path",json,candidate);
        assertEquals(2,path.skills().getFirst().effects().getFirst().atRank(2).amountPerRank()*2);
        assertTrue(candidate.finish().isEmpty());
        var invalid=json.deepCopy();invalid.getAsJsonArray("skills").get(0).getAsJsonObject().getAsJsonArray("effects").get(0).getAsJsonObject().getAsJsonArray("rank_values").set(1,new com.google.gson.JsonPrimitive(6));
        assertThrows(IllegalArgumentException.class,()->PathJson.read("fixture:path",invalid,registry.beginCompilation()));
    }
}
