package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.SpellMagnitudeScope;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpellMagnitudeScopeTest {
    @Test void onlyExactActionActorAndWorldClaimOnce(){
        Object a=new Object(),p=new Object(),w=new Object();
        assertEquals(1f,SpellMagnitudeScope.claim(a,p,w));
        try(var scope=SpellMagnitudeScope.open(a,p,w,4)){
            assertEquals(1f,SpellMagnitudeScope.claim(a,new Object(),w));
            assertEquals(1f,SpellMagnitudeScope.claim(a,p,new Object()));
            assertEquals(4f,SpellMagnitudeScope.claim(a,p,w));
            assertEquals(1f,SpellMagnitudeScope.claim(a,p,w));
        }
        assertEquals(1f,SpellMagnitudeScope.claim(a,p,w));
    }
    @Test void nestedAndExceptionalCallsDoNotLeak(){
        Object a=new Object(),p=new Object(),w=new Object();
        try(var outer=SpellMagnitudeScope.open(a,p,w,4)){
            assertThrows(IllegalStateException.class,()->{
                try(var inner=SpellMagnitudeScope.open(a,p,w,1)){
                    assertEquals(1f,SpellMagnitudeScope.claim(a,p,w));
                    throw new IllegalStateException();
                }
            });
            assertEquals(4f,SpellMagnitudeScope.claim(a,p,w));
        }
        assertEquals(1f,SpellMagnitudeScope.claim(a,p,w));
    }
    @Test void finitePositiveMagnitudeAndNativeFlatComponent(){
        assertEquals(40f,SpellMagnitudeScope.scale(10,4));
        assertEquals(0f,SpellMagnitudeScope.scale(0,4));
        assertEquals(-1f,SpellMagnitudeScope.scale(-1,4));
        assertEquals(10f,SpellMagnitudeScope.scale(10,Float.NaN));
        assertEquals(10f,SpellMagnitudeScope.scale(10,6));
        assertEquals(Float.MAX_VALUE,SpellMagnitudeScope.scale(Float.MAX_VALUE,4));
        // Lightning 5 base + flat 2 + two amps at 3 + wet 2.
        // Intrinsic components each scale once, flat native addition stays flat.
        assertEquals(54f,SpellMagnitudeScope.scale(5,4)+2+2*SpellMagnitudeScope.scale(3,4)+SpellMagnitudeScope.scale(2,4));
    }

    @Test void rocketAndCinderNativeComponentsStayDistinct(){
        // Rocket damage already contains native item star count and distance.
        // No change to payload, line of sight, radius, or count.
        assertEquals(28f,SpellMagnitudeScope.scale(7,4));
        assertEquals(14f,SpellMagnitudeScope.scale(3.5f,4));
        assertEquals(0f,SpellMagnitudeScope.scale(0,4));
        assertEquals(7f,SpellMagnitudeScope.scale(7,1));
        // Cinder scales the glyph base only; native velocity and block state
        // bonus apply once after that calculation.
        assertEquals(11f,2*SpellMagnitudeScope.scale(1,4)+3);
        assertEquals(5f,2*SpellMagnitudeScope.scale(1,1)+3);
    }

    @Test void nativeJetAndSpikeBaseBeforeFlatModifiers(){
        for(int general=0;general<=10;general++){
            for(int specialty=0;specialty<=10;specialty++){
                float factor=1+general*.2f+specialty*.1f;
                // Both grounded spike variants and delayed jets carry one
                // scaled base; flat native modifiers remain independent.
                assertEquals(6*factor+2,SpellMagnitudeScope.scale(6,factor)+2,1e-5f);
                // Falling spike keeps native distance calculation and capped
                // reference. Only the marked carrier's magnitude changes.
                for(int blocks=0;blocks<=40;blocks++){
                    float nativeFall=Math.min(20,Math.max(0,blocks-1)*3);
                    assertEquals(nativeFall*factor,SpellMagnitudeScope.scale(nativeFall,factor),1e-5f);
                    assertEquals(nativeFall,SpellMagnitudeScope.scale(nativeFall,1),0f);
                }
            }
        }
        // Separate block-state bonus remains unscaled on the collision path.
        assertEquals(2*4*2+3,2*SpellMagnitudeScope.scale(2,4)+3,0f);
        assertEquals(2*2+3,2*SpellMagnitudeScope.scale(2,1)+3,0f);
    }
}
