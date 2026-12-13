package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.ChallengeHudSpec;
import io.github.heatwaveqc.tyr.progression.data.ChallengeMenuProjection;
import io.github.heatwaveqc.tyr.progression.data.PresentationSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import io.github.heatwaveqc.tyr.progression.core.ProgressionMath;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChallengeMenuProjectionTest {
    @Test void configuredRailsShowActualProgressAndCompletion(){
        var a=new Definition.Milestone("t:a",List.of(new Definition.Criterion("external","t:signal",5)),List.of(),0,0,"First",true);
        var b=new Definition.Milestone("t:b",List.of(new Definition.Criterion("external","t:next",3)),List.of("t:a"),0,0,"Second",true);
        var path=new Definition.Path("t:path","",List.of(0L),1,List.of(),List.of(a,b),List.of());
        var title=new ChallengeHudSpec.Text("Challenges","");
        var lane=new ChallengeHudSpec.Lane("test",title,List.of(
            new ChallengeHudSpec.Objective("t:a",List.of(new ChallengeHudSpec.Text("First deed",""))),
            new ChallengeHudSpec.Objective("t:b",List.of(new ChallengeHudSpec.Text("Second deed","")))),"left");
        var track=Track.empty().joinedAtRankOne(0).withCounter(ProgressionMath.counterKey("t:a",0),2);
        var rows=ChallengeMenuProjection.project(path,track,List.of(lane)).get(0).getAsJsonObject().getAsJsonArray("entries");
        assertEquals("active",rows.get(0).getAsJsonObject().get("status").getAsString());
        assertEquals(2,rows.get(0).getAsJsonObject().getAsJsonArray("criteria").get(0).getAsJsonObject().get("current").getAsInt());
        assertEquals("locked",rows.get(1).getAsJsonObject().get("status").getAsString());
        rows=ChallengeMenuProjection.project(path,track.complete("t:a"),List.of(lane)).get(0).getAsJsonObject().getAsJsonArray("entries");
        assertEquals("complete",rows.get(0).getAsJsonObject().get("status").getAsString());
        assertEquals(5,rows.get(0).getAsJsonObject().getAsJsonArray("criteria").get(0).getAsJsonObject().get("current").getAsInt());
        assertEquals("active",rows.get(1).getAsJsonObject().get("status").getAsString());
        assertTrue(ChallengeMenuProjection.project(path,Track.empty(),List.of(lane)).isEmpty());
    }
    @Test void authoredLaneOrderIsIndependentOfMechanicalSkillOrder(){
        var raw=JsonParser.parseString("{\"lane_order\":[\"Martial Arts\",\"Earthly Arts\"]}").getAsJsonObject();
        assertEquals(List.of("Martial Arts","Earthly Arts"),PresentationSpec.parse(raw).laneOrder());
        assertTrue(PresentationSpec.empty().laneOrder().isEmpty());
        assertThrows(IllegalArgumentException.class,()->PresentationSpec.parse(JsonParser.parseString("{\"lane_order\":[\"A\",\"A\"]}").getAsJsonObject()));
    }
    @Test void optionalPresentationPhaseAndSideAreValidated(){
        assertEquals("unlimited",PresentationSpec.parse(JsonParser.parseString("{\"phase\":\"unlimited\"}").getAsJsonObject()).phase());
        assertEquals("",PresentationSpec.empty().phase());
        assertThrows(IllegalArgumentException.class,()->new PresentationSpec("","","","unknown"));
        assertThrows(IllegalArgumentException.class,()->new ChallengeHudSpec.Lane("test",new ChallengeHudSpec.Text("Title",""),List.of(),"middle"));
    }
}
