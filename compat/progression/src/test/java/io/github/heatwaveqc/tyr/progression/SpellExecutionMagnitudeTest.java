package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.SpellExecutionMagnitude;
import io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class SpellExecutionMagnitudeTest {
    @Test void exactIdentityAndIndependentBaseReads(){
        Object action=new Object(),actor=new Object(),world=new Object(),tool=new Object();
        assertEquals(1f,SpellExecutionMagnitude.factor(action,actor,world,tool));
        SpellExecutionMagnitude.run(action,actor,world,tool,4f,()->{
            assertEquals(4f,SpellExecutionMagnitude.factor(action,actor,world,tool));
            assertEquals(8f,SpellExecutionMagnitude.scale(action,actor,world,tool,2f));
            assertEquals(12f,SpellExecutionMagnitude.scale(action,actor,world,tool,3f));
            assertEquals(1f,SpellExecutionMagnitude.factor(new Object(),actor,world,tool));
            assertEquals(1f,SpellExecutionMagnitude.factor(action,new Object(),world,tool));
            assertEquals(1f,SpellExecutionMagnitude.factor(action,actor,new Object(),tool));
            assertEquals(1f,SpellExecutionMagnitude.factor(action,actor,world,new Object()));
        });
        assertEquals(1f,SpellExecutionMagnitude.factor(action,actor,world,tool));
    }

    @Test void nestedNeutralAndExceptionRestore(){
        Object a=new Object(),p=new Object(),w=new Object(),t=new Object();
        SpellExecutionMagnitude.run(a,p,w,t,4f,()->{
            assertThrows(IllegalStateException.class,()->SpellExecutionMagnitude.run(null,p,w,t,1f,()->{
                assertEquals(1f,SpellExecutionMagnitude.factor(a,p,w,t));
                throw new IllegalStateException();
            }));
            assertEquals(4f,SpellExecutionMagnitude.factor(a,p,w,t));
        });
        assertThrows(IllegalStateException.class,()->SpellExecutionMagnitude.run(a,p,w,t,3f,()->{
            throw new IllegalStateException();
        }));
        assertEquals(1f,SpellExecutionMagnitude.factor(a,p,w,t));
    }

    @Test void threadIsolationAndMalformedFactor() throws InterruptedException {
        Object a=new Object(),p=new Object(),w=new Object(),t=new Object();
        AtomicReference<Float> seen=new AtomicReference<>();
        SpellExecutionMagnitude.run(a,p,w,t,4f,()->{
            Thread worker=new Thread(()->seen.set(SpellExecutionMagnitude.factor(a,p,w,t)));
            worker.start();
            try{worker.join();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}
            assertEquals(4f,SpellExecutionMagnitude.factor(a,p,w,t));
        });
        assertEquals(1f,seen.get().floatValue());
        for(float invalid:new float[]{Float.NaN,Float.POSITIVE_INFINITY,0,6,-1}){
            SpellExecutionMagnitude.run(a,p,w,t,invalid,()->
                assertEquals(2f,SpellExecutionMagnitude.scale(a,p,w,t,2f)));
        }
    }

    @Test void nativeFlatBonusesAndChainRemainIndependent(){
        Object a=new Object(),p=new Object(),w=new Object(),t=new Object();
        for(int g=0;g<=10;g++)for(int s=0;s<=10;s++)for(int alt=0;alt<=10;alt++){
            double rate=MagicAffinityMath.combine(List.of(
                new MagicAffinityMath.Contribution("",g*.2),
                new MagicAffinityMath.Contribution("test:element",s*.1),
                new MagicAffinityMath.Contribution("test:element",alt*.1)));
            float factor=(float)MagicAffinityMath.apply(1,rate);
            float expected=1+g*.2f+Math.max(s,alt)*.1f;
            SpellExecutionMagnitude.run(a,p,w,t,factor,()->{
                float multiplier=SpellExecutionMagnitude.scale(a,p,w,t,1.5f);
                assertEquals(expected*1.5f,multiplier,1e-5f);
                float low=8*multiplier+10,high=12*multiplier+10;
                assertEquals(8*1.5f*expected+10,low,1e-4f);
                assertEquals(12*1.5f*expected+10,high,1e-4f);
                assertTrue(high>=low);
                assertEquals((8*1.5f*expected+10)/2,low/2,1e-4f);
                assertEquals(0f,SpellExecutionMagnitude.scale(a,p,w,t,0));
                assertEquals(-1f,SpellExecutionMagnitude.scale(a,p,w,t,-1));
            });
        }
    }
}
