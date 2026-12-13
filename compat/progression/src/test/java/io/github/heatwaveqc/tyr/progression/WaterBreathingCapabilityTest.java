package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.WaterBreathingPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import static org.junit.jupiter.api.Assertions.*;

class WaterBreathingCapabilityTest {
    private record Active(Definition.Effect effect,int rank) implements CapabilityRegistry.RankedEffect {}

    private static String path(String params) {
        return """
            {"schema":1,"rank_xp":[0,10],"skills":[
              {"id":"fixture:breath","max_rank":2,"effects":[
                {"type":"water_breathing","params":%s}]}]}
            """.formatted(params);
    }

    private static Definition.Effect read(String json,CapabilityRegistry.Compilation<?> candidate) {
        return PathJson.read("fixture:path",JsonParser.parseString(json).getAsJsonObject(),candidate)
            .skills().getFirst().effects().getFirst();
    }

    @Test void preservesLegacyAirWritesAcrossRanksAndCadence() {
        for(boolean full:List.of(false,true))for(boolean wet:List.of(false,true))
            for(int rank=0;rank<=3;rank++)for(int tick=0;tick<15;tick++)
                for(int air:new int[]{-20,0,100,299,300}) {
                    OptionalInt expected=OptionalInt.empty();
                    if(wet&&rank>0) {
                        if(rank>=2||full)expected=OptionalInt.of(300);
                        else if(tick%5==0)expected=OptionalInt.of(Math.min(300,air+2));
                    }
                    assertEquals(expected,new WaterBreathingPolicy(full).airWrite(wet,rank,tick,air,300));
                }
    }

    @Test void productionParserUsesRegisteredBuiltinValidation() {
        var good=JsonParser.parseString(path("{\"full_breathing\":\"true\"}")).getAsJsonObject();
        var bad=JsonParser.parseString(path("{\"full_breathing\":\"yes\"}")).getAsJsonObject();
        assertEquals("water_breathing",PathJson.read("fixture:path",good).skills().getFirst().effects().getFirst().type());
        assertThrows(IllegalArgumentException.class,()->PathJson.read("fixture:path",bad));
        var scheduled=JsonParser.parseString(path("{}").replace("\"params\"","\"rank_values\":[1,2],\"params\"")).getAsJsonObject();
        assertThrows(IllegalArgumentException.class,()->PathJson.read("fixture:path",scheduled));
    }

    @Test void firstEligibleBindingWinsAndRouteCannotDoubleDispatch() {
        var registry=new CapabilityRegistry<WaterBreathingPolicy>("attribute"::equals,MechanicalSpec::validate);
        var capability=new CapabilityRegistry.Capability<WaterBreathingPolicy,WaterBreathingPolicy>() {
            @Override public WaterBreathingPolicy decode(Definition.Effect e){return WaterBreathingPolicy.decode(e);}
            @Override public WaterBreathingPolicy bind(WaterBreathingPolicy p){return p;}
        };
        registry.registerBuiltin("water_breathing",capability,"before_purification",CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        assertThrows(IllegalArgumentException.class,()->registry.registerBuiltin("attribute",capability,"before_purification",CapabilityRegistry.Multiplicity.FIRST_PER_TYPE));
        assertThrows(IllegalArgumentException.class,()->registry.registerBuiltin("water_breathing",capability,"before_purification",CapabilityRegistry.Multiplicity.FIRST_PER_TYPE));
        var candidate=registry.beginCompilation();
        var partial=read(path("{}"),candidate);
        var full=read(path("{\"full_breathing\":true}"),candidate);
        var snapshot=candidate.finish();
        var writes=new ArrayList<Integer>();
        CapabilityRegistry.Invoker<WaterBreathingPolicy> invoke=(policy,e,rank)->policy.airWrite(true,rank,5,100,300).ifPresent(writes::add);
        var effects=List.of(new Active(full,0),new Active(partial,1),new Active(full,2));
        snapshot.dispatch(effects,invoke);
        assertTrue(writes.isEmpty());
        snapshot.dispatch("before_purification",effects,invoke);
        assertEquals(List.of(102),writes);
        snapshot.dispatch("before_purification",List.of(new Active(full,1),new Active(partial,1)),invoke);
        assertEquals(List.of(102,300),writes);
        assertFalse(snapshot.hasRoute(CapabilityRegistry.DEFAULT_ROUTE));
    }
}
