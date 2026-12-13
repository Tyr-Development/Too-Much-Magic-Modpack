package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.MagicSkillMath;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class MagicSkillMathTest {
    @Test void exactDoublingAndAggregateBounds(){
        assertEquals(200d,MagicSkillMath.increase(100,1,1));
        assertEquals(200d,MagicSkillMath.increase(100,1.5,1));
        assertEquals(100d,MagicSkillMath.increase(100,0,1));
        assertEquals(-5d,MagicSkillMath.increase(-5,1,1));
        assertEquals(0d,MagicSkillMath.increase(0,1,1));
        assertEquals(0d,MagicSkillMath.cap(Double.NaN,1));
    }
    @Test void largePersonalCapacityAndIntegerHeadroom(){
        double cap=MagicSkillMath.LARGE_PERSONAL_CAPACITY_LIMIT;
        int ceiling=Integer.MAX_VALUE/4;
        for(int rank=0;rank<=10;rank++){
            assertEquals(100d*(1+rank),MagicSkillMath.increase(100,rank,cap));
            assertEquals(100*(1+rank),MagicSkillMath.boundedPositiveInt(100,MagicSkillMath.increase(100,rank,cap),ceiling));
        }
        assertEquals(1200d,MagicSkillMath.increase(100,11,cap));
        assertEquals(1300d,MagicSkillMath.increase(100,99,cap));
        assertEquals(300d,MagicSkillMath.increase(100,99,2));
        assertEquals(ceiling,MagicSkillMath.boundedPositiveInt(100_000_000,1_100_000_000d,ceiling));
        assertEquals(Integer.MAX_VALUE-1,MagicSkillMath.boundedPositiveInt(Integer.MAX_VALUE-1,1e20,ceiling));
        assertEquals(100,MagicSkillMath.boundedPositiveInt(100,Double.POSITIVE_INFINITY,ceiling));
        assertEquals(100,MagicSkillMath.boundedPositiveInt(100,99,ceiling));
        assertEquals(0,MagicSkillMath.boundedPositiveInt(0,100,ceiling));
        assertEquals(-5,MagicSkillMath.boundedPositiveInt(-5,100,ceiling));
        assertEquals(121,MagicSkillMath.boundedPositiveInt(100,121.99,ceiling));
    }
    @Test void finitePositivePricesAndTimers(){
        assertEquals(7,MagicSkillMath.reduce(10,.3,.95));
        assertEquals(5,MagicSkillMath.reduce(100,1,.95));
        assertEquals(1,MagicSkillMath.reduce(100,1,1));
        assertEquals(1,MagicSkillMath.reduce(1,.5,1));
        assertEquals(0,MagicSkillMath.reduce(0,1,1));
        assertEquals(-1,MagicSkillMath.reduce(-1,1,1));
        assertEquals(500,MagicSkillMath.reduce(1000,.5,1));
        assertEquals(Long.MAX_VALUE,MagicSkillMath.reduce(Long.MAX_VALUE,0,1));
    }
    private Definition.Effect effect(String type,String target,double value){
        return new Definition.Effect(type,"","add_value",target,"","",value,0,false,false,Map.of());
    }
    @Test void modifiersRequireExactScope(){
        for(String type:new String[]{"magic_resource_capacity","magic_resource_recovery","magic_potency","magic_cast_time_reduction","magic_cooldown_reduction"}){
            assertTrue(MechanicalSpec.known(type));
            assertDoesNotThrow(()->MechanicalSpec.validate(effect(type,"example:active_spell",.2)));
            assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(type,"*",.2)));
            assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(type,"#example:all",.2)));
            assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(type,"example:active_spell",1.01)));
        }
    }
}
