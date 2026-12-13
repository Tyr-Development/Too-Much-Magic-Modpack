package io.github.heatwaveqc.tyr.progression;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class MagicAffinityCatalogTest {
    private static JsonElement resource(String path)throws Exception{
        try(var input=MagicAffinityCatalogTest.class.getResourceAsStream(path)){
            assertNotNull(input,path);
            return JsonParser.parseReader(new InputStreamReader(input,StandardCharsets.UTF_8));
        }
    }
    @Test void exactMultiAffinitySeedAndSeparateDamageTags()throws Exception{
        var files=new HashMap<String,JsonElement>();
        for(String tag:Set.of("holy","demonic","nature","necromancy","blood","celestial","solar","lunar","fire","frost","storm","water","earth","wind","void","eldritch","arcane","spirit","curse","life","healing","protection","summoning")){
            files.put("tyr_progression:magic/"+tag,resource("/data/tyr_progression/tyr_progression/magic_affinities/magic/"+tag+".json"));
            var damage=resource("/data/tyr_progression/tags/damage_type/magic/"+tag+".json").getAsJsonObject();
            assertFalse(damage.get("replace").getAsBoolean());
            for(var member:damage.getAsJsonArray("values"))assertFalse(member.getAsJsonObject().get("required").getAsBoolean());
        }
        var catalog=MagicAffinityCatalog.read(files);
        assertEquals(Set.of("tyr_progression:magic/holy"),MagicAffinityCatalog.tags(catalog,new Action("school","irons_spellbooks:holy")));
        assertEquals(Set.of("tyr_progression:magic/demonic","tyr_progression:magic/necromancy","tyr_progression:magic/curse"),
            MagicAffinityCatalog.tags(catalog,new Action("focus","goety:killing_focus")));
        assertTrue(MagicAffinityCatalog.tags(catalog,new Action("spell","goety:killing_focus")).isEmpty());
        assertTrue(MagicAffinityCatalog.tags(catalog,new Action("school","goety:nether")).isEmpty());
        assertTrue(MagicAffinityCatalog.tags(catalog,new Action("spell","example:unknown")).isEmpty());
        assertThrows(UnsupportedOperationException.class,()->catalog.clear());
    }
    @Test void nativeCategoryCrosswalkUsesActualAspectNotPayer()throws Exception{
        var files=new HashMap<String,JsonElement>();
        for(String tag:Set.of("holy","demonic","necromancy","blood","celestial","solar","lunar","fire","water","earth","wind","void","eldritch","arcane","abjuration","conjuration","manipulation","elemental","nether","ill","umbral","evocation","nature")){
            files.put("tyr_progression:magic/"+tag,resource("/data/tyr_progression/tyr_progression/magic_affinities/magic/"+tag+".json"));
        }
        var catalog=MagicAffinityCatalog.read(files);
        assertEquals(Set.of("tyr_progression:magic/holy"),MagicAffinityCatalog.tags(catalog,new Action("payload_source","primalmagick:hallowed")));
        assertEquals(Set.of("tyr_progression:magic/holy"),MagicAffinityCatalog.tags(catalog,new Action("spirit_aspect","malum:sacred")));
        assertEquals(Set.of("tyr_progression:magic/demonic"),MagicAffinityCatalog.tags(catalog,new Action("spirit_aspect","malum:wicked")));
        assertEquals(Set.of("tyr_progression:magic/fire","tyr_progression:magic/conjuration"),
            MagicAffinityCatalog.tagsFor(catalog,java.util.List.of(new Action("school","ars_nouveau:fire"),
                new Action("school","ars_nouveau:conjuration"),new Action("school","ars_nouveau:fire"))));
        assertEquals(Set.of("tyr_progression:magic/celestial","tyr_progression:magic/solar"),MagicAffinityCatalog.tags(catalog,new Action("payload_source","primalmagick:sun")));
        assertEquals(Set.of("tyr_progression:magic/nether"),MagicAffinityCatalog.tags(catalog,new Action("school","goety:nether")));
        assertTrue(MagicAffinityCatalog.tags(catalog,new Action("spell","primalmagick:infernal")).isEmpty());
        assertTrue(MagicAffinityCatalog.tags(catalog,new Action("effect","pastel:red")).isEmpty());
        assertTrue(MagicAffinityCatalog.tags(catalog,new Action("school","ars_elemental:fire")).isEmpty());
    }
    @Test void ownerApprovedProviderDefaultsAndMergedAffinities()throws Exception{
        var files=new HashMap<String,JsonElement>();
        for(String tag:Set.of("arcane","demonic","nature","blood","celestial","earth","evocation")){
            files.put("tyr_progression:magic/"+tag,resource("/data/tyr_progression/tyr_progression/magic_affinities/magic/"+tag+".json"));
        }
        var catalog=MagicAffinityCatalog.read(files);
        for(String provider:java.util.List.of("psi","hexcasting"))
            assertEquals(Set.of("tyr_progression:magic/arcane"),MagicAffinityCatalog.tagsForProvider(catalog,provider,java.util.List.of()));
        for(String provider:java.util.List.of("botania","totemic","rootsclassic","feywild"))
            assertEquals(Set.of("tyr_progression:magic/nature"),MagicAffinityCatalog.tagsForProvider(catalog,provider,java.util.List.of()));
        for(String provider:java.util.List.of("neovitae","mahoutsukai"))
            assertEquals(Set.of("tyr_progression:magic/blood"),MagicAffinityCatalog.tagsForProvider(catalog,provider,java.util.List.of()));
        assertEquals(Set.of("tyr_progression:magic/demonic"),MagicAffinityCatalog.tagsForProvider(catalog,"occultism",java.util.List.of()));
        assertEquals(Set.of("tyr_progression:magic/celestial"),MagicAffinityCatalog.tagsForProvider(catalog,"astralsorcery",java.util.List.of()));
        assertEquals(Set.of("tyr_progression:magic/arcane"),MagicAffinityCatalog.tags(catalog,new Action("school","irons_spellbooks:ender")));
        assertEquals(Set.of("tyr_progression:magic/arcane","tyr_progression:magic/evocation"),MagicAffinityCatalog.tags(catalog,new Action("school","irons_spellbooks:evocation")));
        assertEquals(Set.of("tyr_progression:magic/arcane","tyr_progression:magic/earth"),
            MagicAffinityCatalog.tagsForProvider(catalog,"ars_nouveau",java.util.List.of(new Action("glyph","ars_nouveau:glyph_break"),new Action("school","ars_nouveau:earth"))));
        assertEquals(Set.of("tyr_progression:magic/arcane"),MagicAffinityCatalog.tags(catalog,new Action("glyph","ars_nouveau:glyph_harm")));
        assertTrue(MagicAffinityCatalog.tagsForProvider(catalog,"pastel",java.util.List.of()).isEmpty());
        assertTrue(MagicAffinityCatalog.tags(catalog,new Action("spell","occultism:unknown")).isEmpty());
        assertThrows(IllegalArgumentException.class,()->new Action("provider","occultism:all"));
    }
    @Test void witchyProvidersAndUnicornNativeElements()throws Exception{
        var files=new HashMap<String,JsonElement>();
        for(String tag:Set.of("holy","nature","frost","water","fire","storm","witchy","blood","lunar","solar","demonic","curse","arcane","spirit")){
            files.put("tyr_progression:magic/"+tag,resource("/data/tyr_progression/tyr_progression/magic_affinities/magic/"+tag+".json"));
        }
        var catalog=MagicAffinityCatalog.read(files);
        for(String provider:java.util.List.of("witchery","enchanted","hexerei"))
            assertEquals(Set.of("tyr_progression:magic/witchy"),MagicAffinityCatalog.tagsForProvider(catalog,provider,java.util.List.of()));
        assertEquals(Set.of("tyr_progression:magic/witchy","tyr_progression:magic/blood"),
            MagicAffinityCatalog.tagsForProvider(catalog,"witchery",java.util.List.of(new Action("ability","witchery:drink_blood"))));
        assertEquals(Set.of("tyr_progression:magic/witchy","tyr_progression:magic/lunar","tyr_progression:magic/curse"),
            MagicAffinityCatalog.tagsForProvider(catalog,"witchery",java.util.List.of(new Action("ritual","witchery:ritual/curse_of_the_wolf"))));
        assertEquals(Set.of("tyr_progression:magic/witchy","tyr_progression:magic/demonic"),
            MagicAffinityCatalog.tagsForProvider(catalog,"witchery",java.util.List.of(new Action("ritual","witchery:ritual/summon_demon"))));
        for(String id:java.util.List.of("rainbow_bridge","light_flash","guiding_light","light_blast","light_shield","rainbow_vision","rainbow_starfall"))
            assertEquals(Set.of("tyr_progression:magic/holy"),MagicAffinityCatalog.tags(catalog,new Action("ability","unicornacademy:"+id)));
        for(String id:java.util.List.of("vine_manipulation","plant_growth","plant_resizing","vine_barrier","butterfly_vision"))
            assertEquals(Set.of("tyr_progression:magic/nature"),MagicAffinityCatalog.tags(catalog,new Action("ability","unicornacademy:"+id)));
        for(String id:java.util.List.of("ground_freeze","ice_blast","ice_wall","ice_slide","time_freeze"))
            assertEquals(Set.of("tyr_progression:magic/frost"),MagicAffinityCatalog.tags(catalog,new Action("ability","unicornacademy:"+id)));
        for(String id:java.util.List.of("water_creation","water_manipulation","water_shield","bubble"))
            assertEquals(Set.of("tyr_progression:magic/water"),MagicAffinityCatalog.tags(catalog,new Action("ability","unicornacademy:"+id)));
        for(String id:java.util.List.of("fireball","heated_hooves","fire_wall","fire_pillar","fiery_speed"))
            assertEquals(Set.of("tyr_progression:magic/fire"),MagicAffinityCatalog.tags(catalog,new Action("ability","unicornacademy:"+id)));
        for(String id:java.util.List.of("lightning_strike","weather_manipulation","tornado","thunder_shockwave","flying_lightning"))
            assertEquals(Set.of("tyr_progression:magic/storm"),MagicAffinityCatalog.tags(catalog,new Action("ability","unicornacademy:"+id)));
        assertTrue(MagicAffinityCatalog.tagsForProvider(catalog,"unicornacademy",java.util.List.of()).isEmpty());
        assertTrue(MagicAffinityCatalog.tagsForProvider(catalog,"swem",java.util.List.of()).isEmpty());
        for(String provider:java.util.List.of("ribbits","ghosts","golemoverhaul","crittersandcompanions"))
            assertTrue(MagicAffinityCatalog.tagsForProvider(catalog,provider,java.util.List.of()).isEmpty());
        assertEquals(Set.of("tyr_progression:magic/nature"),MagicAffinityCatalog.tagsForProvider(catalog,"feywild",java.util.List.of()));
        assertNull(MagicAffinityCatalogTest.class.getResource("/data/tyr_progression/tyr_progression/magic_affinities/magic/light.json"));
    }
    @Test void badKindsWildcardsAndDuplicateMembersRejected(){
        assertThrows(IllegalArgumentException.class,()->new Action("mod","goety:all"));
        assertThrows(IllegalArgumentException.class,()->new Action("spell","goety:*"));
        var member="{\"kind\":\"spell\",\"id\":\"example:spell\"}";
        var json=JsonParser.parseString("{\"schema\":1,\"values\":["+member+","+member+"]}");
        assertThrows(IllegalArgumentException.class,()->MagicAffinityCatalog.read(Map.of("tyr_progression:magic/test",json)));
    }
}
