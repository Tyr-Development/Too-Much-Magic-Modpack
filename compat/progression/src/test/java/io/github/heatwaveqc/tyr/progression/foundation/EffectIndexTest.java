package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EffectIndexTest {
    private static Definition.Path path(String id,String... effects){
        String body=Arrays.stream(effects).map(type->"{\"type\":\""+type+"\"}").collect(java.util.stream.Collectors.joining(","));
        return PathJson.read(id,JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+body+"]}]}").getAsJsonObject());
    }
    private static List<String> ids(List<EffectIndex.PathEffects> groups){
        return groups.stream().flatMap(g->g.effects().stream()).map(EffectIndex.Candidate::id).toList();
    }
    @Test void routeAndTypeIndexesRetainExactLegacyOrderingAndPositions(){
        var paths=new LinkedHashMap<String,Definition.Path>();
        paths.put("fixture:z",path("fixture:z","water_breathing","armor_lock","water_walk","water_breathing"));
        paths.put("fixture:a",path("fixture:a","armor_lock","water_walk","water_breathing"));
        var index=EffectIndex.build(paths,type->type.equals("armor_lock")?null:"water");
        assertEquals(List.of("fixture/z/fixture/skill/0","fixture/z/fixture/skill/2","fixture/z/fixture/skill/3","fixture/a/fixture/skill/1","fixture/a/fixture/skill/2"),ids(index.route("water")));
        assertEquals(List.of("fixture/z/fixture/skill/0","fixture/z/fixture/skill/3","fixture/a/fixture/skill/2"),ids(index.type("water_breathing")));
        assertEquals(7,ids(index.all()).size());assertTrue(index.route("missing").isEmpty());
        assertEquals(2,index.route("water").size());
        assertThrows(UnsupportedOperationException.class,()->index.route("water").clear());
        assertThrows(UnsupportedOperationException.class,()->index.route("water").getFirst().effects().clear());
    }
    @Test void replacementIndexDoesNotChangePriorSnapshot(){
        var paths=new LinkedHashMap<String,Definition.Path>();
        paths.put("fixture:a",path("fixture:a","water_breathing"));
        var first=EffectIndex.build(paths,type->"old");
        paths.clear();paths.put("fixture:b",path("fixture:b","purification"));
        var second=EffectIndex.build(paths,type->"new");
        assertEquals(1,ids(first.route("old")).size());assertTrue(second.route("old").isEmpty());
        assertEquals(1,ids(second.route("new")).size());assertTrue(second.type("water_breathing").isEmpty());
        assertEquals("fixture:a",first.all().getFirst().path().id());
    }
    @Test void indexOmitsUnrelatedPathsAndEffectsBeforeLiveResolution(){
        var paths=new LinkedHashMap<String,Definition.Path>();
        for(int i=0;i<100;i++)paths.put("fixture:p"+i,path("fixture:p"+i,"armor_lock","reserved_fist","purification"));
        paths.put("fixture:water",path("fixture:water","water_breathing","armor_lock"));
        var index=EffectIndex.build(paths,type->type.equals("water_breathing")?"water":"other");
        assertEquals(302,ids(index.all()).size());
        assertEquals(1,index.route("water").size());
        assertEquals(1,ids(index.route("water")).size());
        assertEquals(301,ids(index.route("other")).size());
    }
    @Test void modeAdminOrderIsIndependentOfToggleOrder(){
        var spec=new ModeRegistry.Spec("armor","fixture:armor","fixture:effect","on","on","off",null,"Armor","Unavailable","off");
        assertEquals("off",spec.adminValue(0));assertEquals("on",spec.adminValue(1));
        assertEquals("off",spec.next("on"));assertEquals("on",spec.defaultValue());
    }
}
