package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.ArsResourceMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArsResourceMathTest {
    @Test void everyRankUsesEarnedBaseNotEquipmentOrPriorBonus(){
        for(int rank=0;rank<=10;rank++){
            assertEquals(100.0*(1+rank),ArsResourceMath.capacity(100,100,rank),1e-9);
            assertEquals(300.0+100*rank,ArsResourceMath.capacity(300,100,rank),1e-9);
            assertEquals(1850.0+1750*rank,ArsResourceMath.capacity(1850,1750,rank),1e-9);
        }
        assertEquals(19350,ArsResourceMath.capacity(1850,1750,10),1e-9);
        assertEquals(10000,ArsResourceMath.capacity(10000,1750,0),1e-9);
        assertEquals(27500,ArsResourceMath.capacity(10000,1750,10),1e-9);
        assertEquals(1300,ArsResourceMath.capacity(100,100,100),1e-9);
    }
    @Test void invalidValuesAndStorageBoundPreserveNative(){
        assertEquals(100,ArsResourceMath.capacity(100,0,10),1e-9);
        assertEquals(100,ArsResourceMath.capacity(100,Double.NaN,10),1e-9);
        assertEquals(100,ArsResourceMath.capacity(100,100,Double.NaN),1e-9);
        assertEquals(100,ArsResourceMath.capacity(100,100,-1),1e-9);
        assertEquals(0,ArsResourceMath.capacity(0,100,10),1e-9);
        assertEquals(100.75,ArsResourceMath.capacity(100.75,100,0),1e-9);
        assertEquals(ArsResourceMath.STORAGE_HEADROOM,ArsResourceMath.capacity(100,100000000,10),1e-9);
        assertEquals((double)Integer.MAX_VALUE,ArsResourceMath.capacity(Integer.MAX_VALUE,100,10),1e-9);
    }
}
