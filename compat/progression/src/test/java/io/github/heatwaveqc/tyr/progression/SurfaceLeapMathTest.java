package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.SurfaceLeapMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SurfaceLeapMathTest {
    @Test void targetApexAccountsForSurfaceDepthAndGravity(){
        for(double g:new double[]{.02,.08,.2})
            for(double d:new double[]{0,.175,.35})
                for(double h:new double[]{2,4,8}){
                    double v=SurfaceLeapMath.launch(h,d,g);
                    assertTrue(v>0&&v<=3);
                    assertEquals(h+d,SurfaceLeapMath.apex(v,g),1e-6);
                }
    }
    @Test void rejectInvalidAndDeepWaterInputs(){
        for(double d:new double[]{-.001,.351,Double.NaN,Double.POSITIVE_INFINITY})
            assertEquals(0,SurfaceLeapMath.launch(2,d,.08));
        for(double g:new double[]{0,.019,.201,Double.NaN})
            assertEquals(0,SurfaceLeapMath.launch(2,0,g));
        for(double h:new double[]{0,-1,17,Double.NaN})
            assertEquals(0,SurfaceLeapMath.launch(h,0,.08));
        assertTrue(SurfaceLeapMath.launch(2,0,.08)<SurfaceLeapMath.launch(4,0,.08));
        assertTrue(SurfaceLeapMath.launch(4,0,.08)<SurfaceLeapMath.launch(8,0,.08));
    }
    private static void parse(String fx){
        PathJson.read("test:leap",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0],\"skills\":[{\"id\":\"test:leap\",\"max_rank\":3,\"effects\":["+fx+"]}]}").getAsJsonObject());
    }
    @Test void cumulativeHeightsAreDeclarative(){
        String fx="""
            {"type":"surface_leap","rank_values":[2,4,8]}
            """;
        assertDoesNotThrow(()->parse(fx));
        assertThrows(IllegalArgumentException.class,()->parse(fx.replace("[2,4,8]","[2,4]")));
        assertThrows(IllegalArgumentException.class,()->parse(fx.replace("[2,4,8]","[2,4,-8]")));
        assertThrows(IllegalArgumentException.class,()->parse(fx.replace("\"rank_values\"","\"target\":\"*\",\"rank_values\"")));
        // The native dragon_blessed condition is compiled by Eligibility on datapack reload; B/C check required.
    }
}
