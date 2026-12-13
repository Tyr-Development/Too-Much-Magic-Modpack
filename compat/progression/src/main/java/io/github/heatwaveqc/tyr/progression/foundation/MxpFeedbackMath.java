package io.github.heatwaveqc.tyr.progression.foundation;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Presentation math only; XP and levels remain authoritative on server. */
public final class MxpFeedbackMath {
    private MxpFeedbackMath(){}
    public static BigDecimal positiveDelta(BigDecimal before,BigDecimal after){
        return after.subtract(before).max(BigDecimal.ZERO);
    }
    public static double fraction(BigDecimal xp,BigDecimal xpPerPoint,boolean capped){
        if(capped)return 1;
        return xp.remainder(xpPerPoint).divide(xpPerPoint,8,RoundingMode.DOWN).doubleValue();
    }
    public static int alpha(int age,int hold,int fade){
        if(age<0||age>=hold+fade)return 0;
        return age<hold?255:255*(hold+fade-age)/fade;
    }
}
