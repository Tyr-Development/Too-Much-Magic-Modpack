package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.CreatureAffinityPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CreatureAffinityPolicyTest {
    @Test void precedenceIsExhaustive(){
        for(int i=0;i<8;i++)
            assertEquals(i==1,CreatureAffinityPolicy.suppress((i&1)!=0,(i&2)!=0,(i&4)!=0));
    }
    @Test void windowIsExactlySixHundredTicksAndRejectsInvalidClock(){
        assertTrue(CreatureAffinityPolicy.fresh(100,700));
        assertTrue(CreatureAffinityPolicy.fresh(699,700));
        assertFalse(CreatureAffinityPolicy.fresh(700,700));
        assertFalse(CreatureAffinityPolicy.fresh(701,700));
        assertFalse(CreatureAffinityPolicy.fresh(99,700));
        assertFalse(CreatureAffinityPolicy.fresh(-1,1));
        assertFalse(CreatureAffinityPolicy.fresh(0,0));
        assertTrue(CreatureAffinityPolicy.fresh(0,600));
        assertFalse(CreatureAffinityPolicy.fresh(0,601));
    }
}
