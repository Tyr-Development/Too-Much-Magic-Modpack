package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.NativeTimingMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class NativeTimingMathTest {
    @Test void strictTomeThresholdUsesFirstLegalTick(){
        assertEquals(15,NativeTimingMath.strictThreshold(15,0));
        assertEquals(7,NativeTimingMath.strictThreshold(15,.5));
        assertEquals(0,NativeTimingMath.strictThreshold(15,1));
        assertEquals(-1,NativeTimingMath.strictThreshold(-1,.5));
        assertEquals(0,NativeTimingMath.strictThreshold(0,.5));
    }
    @Test void scriptorPreservesOneActualTickEvenWithNativeSilverTongue(){
        assertEquals(50,NativeTimingMath.scriptorCost(100,1,.5));
        assertEquals(10,NativeTimingMath.scriptorCost(10,2,.5));
        assertEquals(15,NativeTimingMath.scriptorCost(21,3,.5));
        assertEquals(4,NativeTimingMath.scriptorCost(4,1,.5));
        assertEquals(0,NativeTimingMath.scriptorCost(0,1,.5));
        assertEquals(-10,NativeTimingMath.scriptorCost(-10,1,.5));
        assertEquals(100,NativeTimingMath.scriptorCost(100,2,0));
        assertEquals(100,NativeTimingMath.scriptorCost(100,0,.5));
    }
}
