package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.SkillGraph;
import io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkillPresentationTest {
    @Test void activePathFallbackNeverReturnsInactivePath(){
        var active=List.of("core","monk");
        assertEquals("monk",SkillPresentation.activePath(active,"monk"));
        assertEquals("core",SkillPresentation.activePath(active,"hunter"));
        assertEquals("core",SkillPresentation.activePath(active,""));
        assertEquals("",SkillPresentation.activePath(List.of(),"monk"));
    }
    @Test void distinguishesAllFourStates(){
        assertEquals(SkillPresentation.State.LOCKED,SkillPresentation.state(0,5,false));
        assertEquals(SkillPresentation.State.AVAILABLE,SkillPresentation.state(0,5,true));
        assertEquals(SkillPresentation.State.IN_PROGRESS,SkillPresentation.state(1,5,true));
        assertEquals(SkillPresentation.State.IN_PROGRESS,SkillPresentation.state(1,5,false));
        assertEquals(SkillPresentation.State.MASTERED,SkillPresentation.state(5,5,false));
    }
    private static SkillPresentation.Choice node(String id,String group,int owned,List<String> all,List<String> any){
        return new SkillPresentation.Choice(id,group,owned,all,any);
    }
    @Test void committedChoiceHidesOnlyImpossibleUnownedBranches(){
        var a=node("a","group",1,List.of(),List.of());
        var b=node("b","group",0,List.of(),List.of());
        var direct=node("direct","",0,List.of("b"),List.of());
        var transitive=node("transitive","",0,List.of("direct"),List.of());
        var optional=node("optional","",0,List.of(),List.of("a","b"));
        var impossibleAny=node("impossibleAny","",0,List.of(),List.of("b","direct"));
        var unrelated=node("unrelated","",0,List.of(),List.of());
        var alreadyOwned=node("owned","",1,List.of("b"),List.of());
        assertEquals(Set.of("b","direct","transitive","impossibleAny"),
            SkillPresentation.hiddenChoices(List.of(a,b,direct,transitive,optional,impossibleAny,unrelated,alreadyOwned)));
        assertTrue(SkillPresentation.hiddenChoices(List.of(node("a","group",0,List.of(),List.of()),b,direct)).isEmpty());
    }
    @Test void compactGroupedLayoutUsesWidthAndPreservesRealEdges(){
        var skills=new java.util.ArrayList<SkillGraph.Skill>();
        for(int i=0;i<8;i++)skills.add(new SkillGraph.Skill("s"+i,i/2,List.of(),List.of()));
        skills.add(new SkillGraph.Skill("child",0,List.of("s0"),List.of()));
        var graph=SkillGraph.arrangeGrouped(skills,8,88,34,8,9);
        assertEquals(8*88+7*8,graph.layout().width());
        assertEquals(0,graph.layout().positions().get("s7").y());
        assertTrue(graph.layout().positions().get("child").y()>graph.layout().positions().get("s0").y());
        assertEquals(List.of(new SkillGraph.Connection("s0","child",false)),graph.connections());
        assertEquals(88,SkillGraph.arrangeGrouped(skills,1,88,34,8,9).layout().width());
    }
}
