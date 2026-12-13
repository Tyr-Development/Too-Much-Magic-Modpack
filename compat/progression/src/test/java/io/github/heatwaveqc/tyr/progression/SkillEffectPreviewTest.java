package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.data.SkillEffectPreview;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkillEffectPreviewTest {
    private Definition.Skill skill(Definition.Effect e){
        return new Definition.Skill("t:skill",3,1,1,0,List.of(),List.of(),List.of(),"",List.of(),List.of(e));
    }
    @Test void nonlinearRanksAreCumulativeNotSummed(){
        var e=new Definition.Effect("attribute","minecraft:generic.max_health","add_value","","","",0,0,false,true,Map.of(),List.of(2d,5d,9d));
        var row=SkillEffectPreview.project(skill(e),1).get(0).getAsJsonObject();
        assertEquals("2",row.get("current").getAsString());
        assertEquals("5",row.get("next").getAsString());
        assertEquals("9",row.get("maximum").getAsString());
        assertEquals("Unarmored",row.get("conditions").getAsString());
        assertFalse(SkillEffectPreview.project(skill(e),3).get(0).getAsJsonObject().has("next"));
    }
    @Test void flyingKickIncludesBaseOnlyWhenOwned(){
        var e=new Definition.Effect("flying_kick","","","","","",1,0,true,true,Map.of("base_radius","2"));
        var row=SkillEffectPreview.project(skill(e),0).get(0).getAsJsonObject();
        assertEquals("0 blocks",row.get("current").getAsString());
        assertEquals("3 blocks",row.get("next").getAsString());
        assertEquals("5 blocks",row.get("maximum").getAsString());
    }
    @Test void unsupportedEffectDoesNotInventNumericalOutput(){
        var e=new Definition.Effect("native_harvest","","","","","",1,0,true,true,Map.of());
        assertFalse(SkillEffectPreview.project(skill(e),1).get(0).getAsJsonObject().has("current"));
    }
}
