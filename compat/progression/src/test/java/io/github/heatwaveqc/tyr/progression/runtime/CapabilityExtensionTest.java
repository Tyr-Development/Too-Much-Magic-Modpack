package io.github.heatwaveqc.tyr.progression.runtime;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.core.ProgressionMath;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Real parser, ownership rank and production generic dispatch; no game classes on JUnit classpath. */
class CapabilityExtensionTest {
    private static final String ID="fixture:counting_tick";
    @FunctionalInterface private interface Counter { void tick(int rank); }
    private record Config(int increment) {}
    private record Active(Definition.Effect effect,int rank) implements CapabilityRegistry.RankedEffect {}

    private static final class CountingCapability implements CapabilityRegistry.Capability<Config,Counter> {
        private final List<Integer> observed;
        private int decoded,bound;
        CountingCapability(List<Integer> observed){this.observed=observed;}
        @Override public Config decode(Definition.Effect effect){
            decoded++;
            int n=Integer.parseInt(effect.params().getOrDefault("increment","0"));
            if(n<1||n>20)throw new IllegalArgumentException("increment must be in [1,20]");
            return new Config(n);
        }
        @Override public Counter bind(Config config){
            bound++;
            return rank -> observed.add(config.increment()*rank);
        }
    }

    private static CapabilityRegistry<Counter> registry(){
        return new CapabilityRegistry<>("attribute"::equals,MechanicalSpec::validate);
    }

    private static String path(String type,String increment){
        return """
            {"schema":1,"rank_xp":[0,10],"skills":[
              {"id":"fixture:count","max_rank":2,"effects":[
                {"type":"%s","params":{"increment":"%s"}}]}]}
            """.formatted(type,increment);
    }
    private static Definition.Path read(CapabilityRegistry.Compilation<Counter> candidate,String json){
        return PathJson.read("fixture:path",JsonParser.parseString(json).getAsJsonObject(),candidate);
    }
    private static List<Active> active(Definition.Path path,Track track){
        var skill=path.skills().getFirst();
        var effect=skill.effects().getFirst();
        int rank=ProgressionMath.effectRank(path,track,skill,effect);
        return rank<1?List.of():List.of(new Active(effect.atRank(rank),rank));
    }
    private static Track owner(int rank){
        return Track.empty().joinedAtRankOne(0).withSkill("fixture:count",rank,0);
    }
    private static void tick(CapabilityRegistry.Compiled<Counter> snapshot,List<Active> effects){
        snapshot.dispatch(effects,(handler,effect,rank)->handler.tick(rank));
    }

    @Test void newCapabilityCompilesOnceAndDispatchesRepeatedlyWithoutRebinding(){
        var observed=new ArrayList<Integer>();
        var capability=new CountingCapability(observed);
        var registry=registry();
        registry.registerCapability(ID,capability);
        var candidate=registry.beginCompilation();
        var path=read(candidate,path(ID,"3"));
        // Identical config in another path is stateless and shares the immutable binding.
        read(candidate,path(ID,"3"));
        var snapshot=candidate.finish();
        assertEquals(1,snapshot.size());
        assertEquals(1,capability.decoded);
        assertEquals(1,capability.bound);
        assertTrue(observed.isEmpty());
        tick(snapshot,active(path,owner(2)));
        tick(snapshot,active(path,owner(1)));
        tick(snapshot,active(path,owner(2)));
        assertEquals(List.of(6,3,6),observed);
        assertEquals(1,capability.decoded);
        assertEquals(1,capability.bound);
        assertThrows(IllegalStateException.class,candidate::finish);
    }

    @Test void unownedAndDepartedTracksDoNotDispatch(){
        var observed=new ArrayList<Integer>();
        var registry=registry();
        registry.registerCapability(ID,new CountingCapability(observed));
        var candidate=registry.beginCompilation();
        var path=read(candidate,path(ID,"4"));
        var snapshot=candidate.finish();
        tick(snapshot,active(path,owner(0)));
        tick(snapshot,active(path,new Track(false,0,1,0,Map.of("fixture:count",2),List.of(),Map.of())));
        assertTrue(observed.isEmpty());
    }

    @Test void invalidAndUnknownConfigurationsFailAtParseTime(){
        var registry=registry();
        registry.registerCapability(ID,new CountingCapability(new ArrayList<>()));
        for(String bad:List.of("0","21","not-a-number"))
            assertThrows(IllegalArgumentException.class,()->read(registry.beginCompilation(),path(ID,bad)));
        assertThrows(IllegalArgumentException.class,()->read(registry.beginCompilation(),path("fixture:unknown","3")));
        assertThrows(IllegalArgumentException.class,()->read(registry().beginCompilation(),path(ID,"3")));
    }

    @Test void duplicateAndInvalidRegistrationCannotReplaceOriginal(){
        var observed=new ArrayList<Integer>();
        var registry=registry();
        registry.registerCapability(ID,new CountingCapability(observed));
        assertThrows(IllegalArgumentException.class,()->registry.registerCapability(ID,new CountingCapability(new ArrayList<>())));
        assertThrows(IllegalArgumentException.class,()->registry.register(ID,rank->{}));
        assertThrows(IllegalArgumentException.class,()->registry.register("attribute",rank->{}));
        assertThrows(IllegalArgumentException.class,()->registry.register("invalid name",rank->{}));
        assertThrows(NullPointerException.class,()->registry.register("fixture:null",null));
        var candidate=registry.beginCompilation();
        var path=read(candidate,path(ID,"3"));
        tick(candidate.finish(),active(path,owner(1)));
        assertEquals(List.of(3),observed);
    }

    @Test void rawHandlerAndSuppliedDispatchOrderArePreserved(){
        var observed=new ArrayList<Integer>();
        var registry=registry();
        registry.registerCapability(ID,new CountingCapability(observed));
        registry.register("fixture:legacy",rank->observed.add(-rank));
        var candidate=registry.beginCompilation();
        var first=read(candidate,path(ID,"3")).skills().getFirst().effects().getFirst();
        var legacy=read(candidate,path("fixture:legacy","1")).skills().getFirst().effects().getFirst();
        tick(candidate.finish(),List.of(new Active(first,2),new Active(legacy,1),new Active(first,0),new Active(first,1)));
        assertEquals(List.of(6,-1,3),observed);
    }

    @Test void rankSchedulesCompileDistinctEffectiveValuesAndRejectInvalidRank(){
        var observed=new ArrayList<Integer>();
        var registry=registry();
        registry.registerCapability(ID,new CountingCapability(observed));
        var scheduled=path(ID,"3").replace("\"params\"","\"rank_values\":[2,6],\"params\"");
        assertThrows(IllegalArgumentException.class,()->read(registry.beginCompilation(),scheduled));
        registry.registerCapability("fixture:scheduled",new CapabilityRegistry.Capability<Double,Counter>(){
            @Override public Double decode(Definition.Effect effect){
                double n=effect.amountPerRank();
                if(n<1||n>4)throw new IllegalArgumentException("bad amount");
                return n;
            }
            @Override public Counter bind(Double value){return rank->observed.add((int)(value*rank));}
            @Override public boolean supportsRankValues(){return true;}
        });
        var valid=scheduled.replace(ID,"fixture:scheduled");
        var candidate=registry.beginCompilation();
        var path=read(candidate,valid);
        var snapshot=candidate.finish();
        assertEquals(2,snapshot.size());
        tick(snapshot,active(path,owner(1)));
        tick(snapshot,active(path,owner(2)));
        assertEquals(List.of(2,6),observed);
        assertThrows(IllegalArgumentException.class,()->read(registry.beginCompilation(),valid.replace("[2,6]","[2,10]")));
    }

    @Test void rejectedCandidateCannotMutatePreviousSnapshotAndReplacementDropsOldBindings(){
        var observed=new ArrayList<Integer>();
        var capability=new CountingCapability(observed);
        var registry=registry();
        registry.registerCapability(ID,capability);
        var first=registry.beginCompilation();
        var oldPath=read(first,path(ID,"3"));
        var old=first.finish();
        var rejected=registry.beginCompilation();
        read(rejected,path(ID,"5"));
        assertThrows(IllegalArgumentException.class,()->read(rejected,path(ID,"21")));
        tick(old,active(oldPath,owner(1)));
        var replacement=registry.beginCompilation();
        var newPath=read(replacement,path(ID,"7"));
        var next=replacement.finish();
        tick(next,active(oldPath,owner(1))); // not in the new snapshot
        tick(next,active(newPath,owner(1)));
        tick(old,active(oldPath,owner(1))); // an already captured old snapshot remains coherent
        tick(CapabilityRegistry.Compiled.empty(),active(newPath,owner(1)));
        assertEquals(List.of(3,7,3),observed);
    }

    @Test void lateRegistrationsAreVisibleOnlyToNewCandidates(){
        var registry=registry();
        var first=registry.beginCompilation();
        registry.registerCapability(ID,new CountingCapability(new ArrayList<>()));
        assertThrows(IllegalArgumentException.class,()->read(first,path(ID,"3")));
        var second=registry.beginCompilation();
        read(second,path(ID,"3"));
        assertEquals(1,second.finish().size());
    }
}
