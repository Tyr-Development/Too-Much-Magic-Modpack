package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class InteractionResolutionMigrationTest {
    private static Definition.Path path(String effects){
        return PathJson.read("fixture:path",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+effects+"]}]}").getAsJsonObject());
    }
    private static Definition.Effect parse(String fx){return path(fx).skills().getFirst().effects().getFirst();}
    @Test void fastHandsPreservesFractionalCadenceAndCap(){
        var c=InteractionPolicy.FastHands.decode(parse("{\"type\":\"fast_hands\",\"weapon\":\"minecraft:bow\",\"per_rank\":0.2}"));
        var s=new InteractionPolicy.BowSettlement();s.contribute(c.contribution(2));
        assertEquals(8,java.util.stream.IntStream.range(0,20).map(s::extraTicks).sum());
        assertEquals(1,s.duration(0,1));assertEquals(9,s.duration(0,10));assertEquals(10,s.duration(8,10));
        s.contribute(10);assertEquals(40,java.util.stream.IntStream.range(0,20).map(s::extraTicks).sum());
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"fast_hands\",\"per_rank\":0.2}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"fast_hands\",\"weapon\":\"minecraft:bow\",\"per_rank\":2.01}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"fast_hands\",\"weapon\":\"minecraft:bow\",\"rank_values\":[0.2,0.4]}"));
    }
    @Test void animalCalmAndBreedAreIndependentAndFirstMatchIsNotFirstConfigured(){
        assertFalse(new InteractionPolicy.AnimalAction(false,false).eligible());
        assertTrue(new InteractionPolicy.AnimalAction(true,false).eligible());
        assertTrue(new InteractionPolicy.AnimalAction(false,true).eligible());
        assertTrue(new InteractionPolicy.AnimalAction(true,true).eligible());
        var p=path("{\"type\":\"animal_friendship\",\"target\":\"minecraft:cow\"},{\"type\":\"animal_friendship\",\"target\":\"minecraft:sheep\"}");
        var reg=new CapabilityRegistry<String>(id->false,e->{});
        reg.registerBuiltin("animal_friendship",new CapabilityRegistry.Capability<String,String>(){
            public String decode(Definition.Effect e){return InteractionPolicy.Friendship.decode(e).selector();}
            public String bind(String c){return c;}
        },"animal",CapabilityRegistry.Multiplicity.EACH);
        var compile=reg.beginCompilation();
        p.skills().getFirst().effects().forEach(compile::validate);
        var compiled=compile.finish();
        var live=new Live();
        var resolved=EffectResolution.resolve(EffectIndex.buildMulti(Map.of(p.id(),p),compiled::routesOfType).route("animal"),live,Active::new);
        var checked=new ArrayList<String>();boolean[] matched={false};
        compiled.dispatchLocated("animal",resolved,(selector,a)->{if(!matched[0]){checked.add(selector);matched[0]=selector.equals("minecraft:sheep");}});
        assertTrue(matched[0]);assertEquals(List.of("minecraft:cow","minecraft:sheep"),checked);
    }
    private record Active(String id,Definition.Effect effect,int rank) implements CapabilityRegistry.RankedEffect{}
    private static final class Live implements EffectResolution.Live{
        Track track=Track.empty().joinedAtRankOne(0).withSkill("fixture:skill",2,0);
        boolean path=true,activation=false,active=false,gate=true,sprint=true,sneak=false,empty=true,unarmored=true;
        int reads;
        public Track track(String id){reads++;return track;}
        public boolean pathEligible(String id){return path;}
        public boolean hasActivation(String p,String s){return activation;}
        public boolean activationActive(String p,String s){return active;}
        public boolean effectEligible(String p,String s,int i){return gate;}
        public boolean sprinting(){return sprint;}
        public boolean sneaking(){return sneak;}
        public boolean emptyHand(){return empty;}
        public boolean unarmored(){return unarmored;}
    }
    @Test void liveConditionsAndRankChangesAreNeverCached(){
        var p=path("{\"type\":\"attribute\",\"attribute\":\"minecraft:generic.attack_damage\",\"rank_values\":[2,6],\"empty_hand\":true,\"unarmored\":true,\"params\":{\"requires_sprinting\":true,\"requires_not_sneaking\":true,\"requires_milestone\":\"fixture:ready\"}}");
        var index=EffectIndex.build(Map.of(p.id(),p),type->"attr");
        var l=new Live();
        // Missing milestone denies the effect without changing the index.
        assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());
        l.track=l.track.complete("fixture:ready");
        assertEquals(6,EffectResolution.resolve(index.route("attr"),l,Active::new).getFirst().effect().amountPerRank()*2);
        l.empty=false;assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());l.empty=true;
        l.unarmored=false;assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());l.unarmored=true;
        l.sprint=false;assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());l.sprint=true;
        l.sneak=true;assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());l.sneak=false;
        l.gate=false;assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());l.gate=true;
        l.track=l.track.withSkill("fixture:skill",1,0);
        var one=EffectResolution.resolve(index.route("attr"),l,Active::new).getFirst();
        assertEquals(1,one.rank());assertEquals(2,one.effect().amountPerRank());
        l.path=false;assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());
        l.path=true;l.track=Track.empty();assertTrue(EffectResolution.resolve(index.route("attr"),l,Active::new).isEmpty());
    }
    @Test void activationAndPassiveEffectsRetainOriginalOrder(){
        var p=path("{\"type\":\"animal_friendship\"},{\"type\":\"animal_friendship\",\"params\":{\"passive\":true}}");
        var i=EffectIndex.build(Map.of(p.id(),p),type->"animal");var l=new Live();l.activation=true;
        var passive=EffectResolution.resolve(i.route("animal"),l,Active::new);
        assertEquals(1,passive.size());assertTrue(passive.getFirst().id().endsWith("/1"));
        l.active=true;
        assertEquals(List.of("fixture/path/fixture/skill/0","fixture/path/fixture/skill/1"),
            EffectResolution.resolve(i.route("animal"),l,Active::new).stream().map(Active::id).toList());
        l.track=l.track.withSkill("fixture:skill",0,0);
        assertTrue(EffectResolution.resolve(i.route("animal"),l,Active::new).isEmpty());
    }
    @Test void indexRouteDoesNotReadUnrelatedPlayerTracks(){
        var a=path("{\"type\":\"animal_friendship\"}");
        var b=new Definition.Path("fixture:other",a.exclusiveGroup(),a.rankXp(),a.pointsPerRank(),a.activities(),a.milestones(),
            path("{\"type\":\"fast_hands\",\"weapon\":\"minecraft:bow\"}").skills());
        var i=EffectIndex.build(Map.of(a.id(),a,b.id(),b),type->type.equals("animal_friendship")?"animal":"bow");
        var l=new Live();
        assertEquals(1,EffectResolution.resolve(i.route("animal"),l,Active::new).size());
        assertEquals(1,l.reads);
        assertTrue(EffectResolution.resolve(i.route("missing"),l,Active::new).isEmpty());
        assertEquals(1,l.reads);
    }
}
