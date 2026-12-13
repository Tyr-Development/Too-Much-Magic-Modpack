package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class LifecycleStateBoundaryTest {
    private static Definition.Effect fx(String type){
        return new Definition.Effect(type,"","add_value","","","",0,0,false,false,Map.of());
    }
    private static Definition.Skill skill(String... types){
        return new Definition.Skill("test:skill",1,1,1,0,List.of(),List.of(),List.of(),"",List.of(),Arrays.stream(types).map(LifecycleStateBoundaryTest::fx).toList());
    }
    @Test void registeredLifecycleHooksOwnPreflightSessionAndNotification(){
        var lifecycle=new ActivationLifecycle<String>();var observed=new ArrayList<String>();
        lifecycle.register("test:pose",new ActivationLifecycle.Hooks<>(){
            public boolean mayStart(String player){return player.equals("ready");}
            public boolean sessionBound(){return true;}
            public void changed(String player){observed.add("pose:"+player);}
        });
        lifecycle.register("test:other",new ActivationLifecycle.Hooks<>(){
            public void changed(String player){observed.add("other:"+player);}
        });
        var selected=skill("test:other","test:pose","test:pose");
        assertFalse(lifecycle.mayStart("blocked",selected));
        assertTrue(lifecycle.mayStart("ready",selected));
        assertTrue(lifecycle.sessionBound(selected));assertFalse(lifecycle.sessionBound(skill("test:ordinary")));
        assertTrue(observed.isEmpty());
        lifecycle.changed("ready",selected);
        assertEquals(List.of("other:ready","pose:ready"),observed);
        assertThrows(IllegalArgumentException.class,()->lifecycle.register("test:pose",new ActivationLifecycle.Hooks<>(){}));
    }
    @Test void cooldownClockRewindBoundariesAndPlayerIsolation(){
        var history=new SourceCooldownHistory();var a=UUID.randomUUID();var b=UUID.randomUUID();
        assertTrue(history.claim(a,"native/0",100,20));
        assertFalse(history.claim(a,"native/0",119,20));assertEquals(100L,history.last(a,"native/0"));
        assertTrue(history.claim(a,"native/0",120,20));assertTrue(history.claim(b,"native/0",120,20));
        assertTrue(history.claim(a,"native/0",5,20));
        assertTrue(history.claim(a,"native/1",5,0));assertTrue(history.claim(a,"native/1",5,0));
        assertThrows(IllegalStateException.class,()->history.reset(a,"native/0",120L));
        history.reset(a,"native/0",5L);assertNull(history.last(a,"native/0"));
        assertEquals(Set.of("native/1"),history.keys(a));
        history.forget(a);assertTrue(history.keys(a).isEmpty());assertEquals(120L,history.last(b,"native/0"));
        history.clear();assertTrue(history.keys(b).isEmpty());
    }
    @Test void strictAndTolerantParametersKeepDifferentContracts(){
        assertEquals(3,ParameterValues.integer(Map.of(),"ticks",3,1,5));
        assertThrows(IllegalArgumentException.class,()->ParameterValues.number(Map.of("x","NaN"),"x",1,0,2));
        assertThrows(IllegalArgumentException.class,()->ParameterValues.bool(Map.of("x","TRUE"),"x",false));
        var bad=new Definition.Effect("test:fx","","add_value","","","",0,0,false,false,Map.of("x","bad"));
        assertEquals(7,ParameterValues.legacyNumber(bad,"x",7));
        assertEquals(3,EffectMath.nextStreak(2,4,true));
        assertEquals(10,EffectMath.heal(.5,2,20,10));
    }
}
