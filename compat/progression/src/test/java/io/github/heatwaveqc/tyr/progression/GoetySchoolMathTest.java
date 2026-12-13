package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.GoetySchoolMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class GoetySchoolMathTest{
    @Test void generalGrantWorksForTypedSchoolsWithoutDoubleStack(){
        assertEquals(100,GoetySchoolMath.selected(0,100,0,false),1e-9);
        assertEquals(120,GoetySchoolMath.selected(20,100,0,false),1e-9);
        assertEquals(120,GoetySchoolMath.selected(70,100,50,false),1e-9);
        assertEquals(140,GoetySchoolMath.selected(140,100,120,false),1e-9);
        assertEquals(20,GoetySchoolMath.selected(20,0,0,false),1e-9);
        assertEquals(2048,GoetySchoolMath.selected(2040,100,0,false),1e-9);
    }
    @Test void preserveNativeGearAndPositivePaidPriceBoundary(){
        assertEquals(.3,GoetySchoolMath.selected(0,.3,0,true),1e-9);
        assertEquals(.5,GoetySchoolMath.selected(.3,.3,.1,true),1e-9);
        assertEquals(.4,GoetySchoolMath.selected(.4,.3,.4,true),1e-9);
        assertEquals(.95,GoetySchoolMath.selected(.9,.3,0,true),1e-9);
        assertEquals(1,GoetySchoolMath.selected(1,.3,0,true),1e-9);
        assertEquals(-.1,GoetySchoolMath.selected(-.1,0,0,true),1e-9);
    }
}
