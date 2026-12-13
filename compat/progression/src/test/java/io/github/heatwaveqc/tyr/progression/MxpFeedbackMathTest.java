package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.MxpFeedbackMath;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MxpFeedbackMathTest {
    private static BigDecimal n(String s){return new BigDecimal(s);}
    @Test void onlyPositiveCommittedDifferencesAreGains(){
        assertEquals(0,MxpFeedbackMath.positiveDelta(n("100"),n("100")).signum());
        assertEquals(0,MxpFeedbackMath.positiveDelta(n("100"),n("1")).signum());
        assertEquals(n("0.5"),MxpFeedbackMath.positiveDelta(n("100"),n("100.5")));
    }
    @Test void progressWrapsAtActualLevelBoundaryAndFillsAtCap(){
        assertEquals(.999,MxpFeedbackMath.fraction(n("999"),n("1000"),false),1e-8);
        assertEquals(0,MxpFeedbackMath.fraction(n("1000"),n("1000"),false),1e-8);
        assertEquals(.125,MxpFeedbackMath.fraction(n("1125"),n("1000"),false),1e-8);
        assertEquals(1,MxpFeedbackMath.fraction(n("1000000"),n("1000"),true),1e-8);
    }
    @Test void fadeExpiresAndDoesNotDisplayNegativeAge(){
        assertEquals(0,MxpFeedbackMath.alpha(-1,60,20));
        assertEquals(255,MxpFeedbackMath.alpha(59,60,20));
        assertEquals(127,MxpFeedbackMath.alpha(70,60,20));
        assertEquals(0,MxpFeedbackMath.alpha(80,60,20));
    }
}
