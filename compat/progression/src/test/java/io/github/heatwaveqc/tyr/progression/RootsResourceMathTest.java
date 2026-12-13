package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.RootsResourceMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RootsResourceMathTest {
    @Test void nativePulseAndRankFiveDoNotMintOnPurchase(){
        assertEquals(new RootsResourceMath.Plan(40,21,false),RootsResourceMath.regen(40,20,21,0,0,0));
        assertEquals(new RootsResourceMath.Plan(80,22,true),RootsResourceMath.regen(40,20,21,0,1,1));
        assertEquals(new RootsResourceMath.Plan(80,24,true),RootsResourceMath.regen(80,22,23,80,1,1));
        assertEquals(new RootsResourceMath.Plan(48,21.2f,true),RootsResourceMath.regen(40,20,21,0,.2,.2));
    }
    @Test void stackedRanksClampAndRespecRestoresNative(){
        assertEquals(new RootsResourceMath.Plan(120,120,true),RootsResourceMath.regen(120,119,120,120,2,2));
        assertEquals(new RootsResourceMath.Plan(40,40,false),RootsResourceMath.regen(80,70,71,80,0,0));
        assertEquals(new RootsResourceMath.Plan(40,40,false),RootsResourceMath.regen(40,40,41,0,0,0));
    }
    @Test void largeCapacityEveryRankStackedAndRemoved(){
        for(int rank=0;rank<=10;rank++){
            float max=40*(1+rank);
            assertEquals(new RootsResourceMath.Plan(max,21,rank>0),
                RootsResourceMath.regen(40,20,21,0,rank,0));
            assertEquals(new RootsResourceMath.Plan(max,21,rank>0),
                RootsResourceMath.regen(max,20,21,max,rank,0));
            assertTrue(RootsResourceMath.validSnapshot(21,max));
        }
        assertEquals(new RootsResourceMath.Plan(480,21,true),RootsResourceMath.regen(40,20,21,0,11,0));
        assertEquals(new RootsResourceMath.Plan(520,23,true),RootsResourceMath.regen(40,20,21,0,100,100));
        assertEquals(new RootsResourceMath.Plan(40,40,false),RootsResourceMath.regen(440,420,421,440,0,0));
        assertEquals(new RootsResourceMath.Plan(440,440,true),RootsResourceMath.regen(440,439,440,440,10,2));
        assertFalse(RootsResourceMath.validSnapshot(21,521));
        assertFalse(RootsResourceMath.validSnapshot(441,440));
        assertFalse(RootsResourceMath.validSnapshot(Float.NaN,440));
        assertFalse(RootsResourceMath.validSnapshot(1,Float.POSITIVE_INFINITY));
        assertNull(RootsResourceMath.regen(440,20,21,0,10,0));
    }
    @Test void foreignCapAndNegativeOrInvalidInputsFailClosed(){
        assertNull(RootsResourceMath.regen(60,20,21,0,1,1));
        assertNull(RootsResourceMath.regen(80,20,19,80,1,1));
        assertNull(RootsResourceMath.regen(40,Float.NaN,21,0,1,1));
    }
}
