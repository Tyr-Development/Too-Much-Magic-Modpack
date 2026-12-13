package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityEffect;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class MagicAffinityMathTest {
    private static final String FIRE="tyr_progression:magic/fire",DEMONIC="tyr_progression:magic/demonic",
        HOLY="tyr_progression:magic/holy",NATURE="tyr_progression:magic/nature",ARCANE="tyr_progression:magic/arcane";
    private static final Set<String> GOOD=Set.of(FIRE,DEMONIC),BAD=Set.of(HOLY,NATURE);
    @Test void classifyOnceAndUnknownIsNotNeutral(){
        assertEquals(MagicAffinityMath.Match.FAVORABLE,MagicAffinityMath.classify(Set.of(FIRE,DEMONIC),GOOD,BAD));
        assertEquals(MagicAffinityMath.Match.OPPOSED,MagicAffinityMath.classify(Set.of(HOLY,NATURE),GOOD,BAD));
        assertEquals(MagicAffinityMath.Match.NEUTRAL,MagicAffinityMath.classify(Set.of(ARCANE),GOOD,BAD));
        assertEquals(MagicAffinityMath.Match.UNKNOWN,MagicAffinityMath.classify(Set.of(),GOOD,BAD));
        assertEquals(MagicAffinityMath.Match.CONFLICT,MagicAffinityMath.classify(Set.of(FIRE,HOLY),GOOD,BAD));
    }
    @Test void endpointsAndEveryInvestmentStep(){
        for(int other=0;other<=24;other++)for(int mastery=0;mastery<=6;mastery++){
            double favored=other*.025+mastery*(.4/6),opposed=(other+mastery)*(-.025),neutral=(other+mastery)*(.25/30);
            assertEquals(100*(1+favored),MagicAffinityMath.apply(100,favored),1e-9);
            assertEquals(100*(1+opposed),MagicAffinityMath.apply(100,opposed),1e-9);
            assertEquals(100*(1+neutral),MagicAffinityMath.apply(100,neutral),1e-9);
            if(other==24&&mastery==6){
                assertEquals(200,MagicAffinityMath.apply(100,favored),1e-9);
                assertEquals(25,MagicAffinityMath.apply(100,opposed),1e-9);
                assertEquals(125,MagicAffinityMath.apply(100,neutral),1e-9);
            }
        }
        assertEquals(0,MagicAffinityMath.apply(0,1),1e-9);
        assertEquals(5,MagicAffinityMath.apply(100,-10),1e-9);
        assertEquals(0,MagicAffinityMath.contribution(MagicAffinityMath.Match.UNKNOWN,1,-.75,.25));
        assertEquals(0,MagicAffinityMath.contribution(MagicAffinityMath.Match.CONFLICT,1,-.75,.25));
    }
    private static MagicAffinityMath.Contribution c(String group,double amount){
        return new MagicAffinityMath.Contribution(group,amount);
    }
    @Test void maximumGroupSelectsStrongestAndPreservesSignedAddition(){
        String group="tyr_progression:example_specialization";
        for(int first=0;first<=10;first++)for(int second=0;second<=10;second++){
            var bonuses=List.of(c("",2),c(group,first*.1),c(group,second*.1));
            assertEquals(100*(3+Math.max(first,second)*.1),
                MagicAffinityMath.apply(100,MagicAffinityMath.combine(bonuses)),1e-9);
        }
        assertEquals(.7,MagicAffinityMath.combine(List.of(c(group,.5),c(group,.5),c("other:group",.4),c("",-.2))),1e-9);
        assertEquals(-.2,MagicAffinityMath.combine(List.of(c("",.4),c("",-.6))),1e-9);
        assertEquals(0,MagicAffinityMath.combine(List.of(c(group,0))),1e-9);
        assertEquals(100,MagicAffinityMath.apply(100,MagicAffinityMath.combine(List.of(c(group,-1)))),1e-9);
        assertEquals(100,MagicAffinityMath.apply(100,MagicAffinityMath.combine(List.of(c(group,Double.NaN)))),1e-9);
    }
    private static Definition.Effect groupEffect(Map<String,String> params){
        return new Definition.Effect("magic_affinity_potency","","add_value","tyr_progression:example","","",.1,0,false,false,params);
    }
    @Test void groupedSchemaIsFavorableOnly(){
        String group="tyr_progression:example_specialization";
        var spec=MagicAffinityEffect.read(groupEffect(Map.of("favorable_tags",FIRE,"maximum_group",group)));
        assertEquals(group,spec.maximumGroup());
        assertTrue(spec.opposed().isEmpty());
        assertEquals(MagicAffinityMath.Match.FAVORABLE,MagicAffinityMath.classify(Set.of(FIRE,DEMONIC),spec.favorable(),spec.opposed()));
        assertEquals(MagicAffinityMath.Match.NEUTRAL,MagicAffinityMath.classify(Set.of(HOLY),spec.favorable(),spec.opposed()));
        assertEquals(0,MagicAffinityMath.contribution(MagicAffinityMath.Match.UNKNOWN,spec.favoredRate(),spec.opposedRate(),spec.neutralRate()));
        assertThrows(IllegalArgumentException.class,()->MagicAffinityEffect.read(groupEffect(Map.of("favorable_tags",FIRE,"maximum_group",""))));
        assertThrows(IllegalArgumentException.class,()->MagicAffinityEffect.read(groupEffect(Map.of("favorable_tags",FIRE,"maximum_group","bad"))));
        assertThrows(IllegalArgumentException.class,()->MagicAffinityEffect.read(groupEffect(Map.of("favorable_tags",FIRE,"maximum_group",group,"opposed_tags",HOLY))));
        assertThrows(IllegalArgumentException.class,()->MagicAffinityEffect.read(groupEffect(Map.of("favorable_tags",FIRE,"maximum_group",group,"neutral_per_rank",".1"))));
        assertThrows(IllegalArgumentException.class,()->MagicAffinityEffect.read(groupEffect(Map.of("favorable_tags",FIRE,"maximum_group",group,"opposed_per_rank","-.1"))));
    }
    @Test void invalidConfigFailsClosed(){
        var params=Map.of("favorable_tags",FIRE+","+DEMONIC,"opposed_tags",HOLY+","+NATURE,"opposed_per_rank","-0.025","neutral_per_rank","0.008333333333333333");
        var effect=new Definition.Effect("magic_affinity_potency","","add_value","tyr_progression:example","","",.025,0,false,false,params);
        assertEquals(-.025,MagicAffinityEffect.read(effect).opposedRate(),1e-9);
        var bad=new Definition.Effect("magic_affinity_potency","","add_value","tyr_progression:example","","",.025,0,false,false,Map.of("favorable_tags",FIRE,"opposed_tags",FIRE));
        assertThrows(IllegalArgumentException.class,()->MagicAffinityEffect.read(bad));
    }
}
