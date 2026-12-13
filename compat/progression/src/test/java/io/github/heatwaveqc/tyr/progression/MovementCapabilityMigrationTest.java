package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.MovementPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.WitheringStarePolicy;
import io.github.heatwaveqc.tyr.progression.core.VirtualElytraPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MovementCapabilityMigrationTest {
    private static Definition.Effect parse(String type,String fields){
        var source="""
            {"schema":1,"rank_xp":[0,10],"skills":[{"id":"fixture:movement","max_rank":2,
            "effects":[{"type":"%s"%s}]}]}
            """.formatted(type,fields);
        return PathJson.read("fixture:path",JsonParser.parseString(source).getAsJsonObject())
            .skills().getFirst().effects().getFirst();
    }

    @Test void leapAndGazeKeepLegacyDefaultsClampAndMalformedFallback(){
        assertEquals(1.2,MovementPolicy.Leap.decode(parse("monk_leap","")).factor());
        assertEquals(1.5,MovementPolicy.Leap.decode(parse("monk_leap",",\"params\":{\"factor\":8}")).factor());
        assertEquals(1.0,MovementPolicy.Leap.decode(parse("monk_leap",",\"params\":{\"factor\":0}")).factor());
        assertEquals(1.2,MovementPolicy.Leap.decode(parse("monk_leap",",\"params\":{\"factor\":\"bad\"}")).factor());
        assertEquals(20,WitheringStarePolicy.decode(parse("withering_stare","")).range());
        assertEquals(24,WitheringStarePolicy.decode(parse("withering_stare",",\"params\":{\"range\":60}")).range());
        assertEquals(2,WitheringStarePolicy.decode(parse("withering_stare",",\"params\":{\"range\":1}")).range());
        assertEquals(20,WitheringStarePolicy.decode(parse("withering_stare",",\"params\":{\"range\":\"bad\"}")).range());
        parse("momentum_glide","");
        assertThrows(IllegalArgumentException.class,()->parse("monk_leap",",\"rank_values\":[1,2]"));
    }

    @Test void bonusSchemasAndRankSchedulesPreserved(){
        String[] ids={"jump_bonus","fall_reduction","glide_control_bonus"};
        double[] max={2,64,.1};
        for(int i=0;i<ids.length;i++){
            String id=ids[i];double limit=max[i];
            assertEquals(limit,MovementPolicy.boundedBonus(parse(id,",\"per_rank\":"+limit),limit));
            assertThrows(IllegalArgumentException.class,()->parse(id,",\"per_rank\":"+(limit+.01)));
            assertThrows(IllegalArgumentException.class,()->parse(id,",\"per_rank\":-0.01"));
            assertThrows(IllegalArgumentException.class,()->parse(id,",\"weapon\":\"minecraft:stick\""));
            var effect=parse(id,",\"rank_values\":["+(limit/2)+","+limit+"]");
            assertEquals(limit,MovementPolicy.boundedBonus(effect.atRank(2),limit)*2,1e-12);
            assertThrows(IllegalArgumentException.class,()->parse(id,",\"rank_values\":[0,"+(limit*3)+"]"));
        }
    }

    @Test void jumpAndFallSettleOnceWithFirstLeapAndAllRankedContributions(){
        var empty=new MovementPolicy.Contributions();
        assertEquals(1,empty.jumpFactor());assertEquals(0,empty.fallReduction());
        for(double factor:List.of(1.0,1.2,1.5))for(double bonus:List.of(0.0,.2,1.0,4.0)){
            var c=new MovementPolicy.Contributions();
            c.leap(factor);c.leap(1.5);c.jumpBonus(bonus/2,2);
            c.fallReduction(.5,2);c.fallReduction(2,3);
            assertEquals(Math.min(3,factor*(1+Math.max(0,bonus))),c.jumpFactor(),1e-12);
            assertEquals(10,c.fallReduction(),1e-12);
            assertEquals(0f,c.fallDistance(5));assertEquals(5f,c.fallDistance(15));
        }
        var c=new MovementPolicy.Contributions();
        c.fallReduction(64,5);
        assertEquals(72f,c.fallDistance(200));
        assertFalse(c.hasGlideAccess());c.glideAccess();assertTrue(c.hasGlideAccess());
        c.glideControl(.02,2);c.glideControl(.03,2);assertEquals(.1,c.glideControl(),1e-12);
    }

    private static MovementPolicy.Vector legacyGlide(MovementPolicy.Vector v,MovementPolicy.Vector look,double control){
        double hl=Math.hypot(look.x(),look.z()),hs=Math.hypot(v.x(),v.z());
        double level=Math.max(0,1-Math.pow(Math.abs(look.y())/.65,2));
        if(hl<.2||level<=0)return null;
        double boost=(.016+Math.min(.1,Math.max(0,control))*.04)*level;
        double x=v.x(),z=v.z();
        if(hs<1.05){double step=Math.min(boost,1.05-hs);x+=look.x()/hl*step;z+=look.z()/hl*step;}
        double lift=.026*level*Math.min(1,Math.max(0,(hs-.2)/.35));
        return new MovementPolicy.Vector(x,v.y()<.065?Math.min(.065,v.y()+lift):v.y(),z);
    }

    @Test void glideParityAcrossPitchSpeedAndRankedControl(){
        for(double speed:List.of(0.0,.2,.55,1.04,1.05,2.0))
            for(double vertical:List.of(-.3,0.0,.064,.065,.5))
                for(double pitch:List.of(-1.0,-.65,-.3,0.0,.3,.65,1.0))
                    for(double control:List.of(0.0,.04,.1,.4)){
                        var v=new MovementPolicy.Vector(speed,vertical,0);
                        var look=new MovementPolicy.Vector(Math.sqrt(1-pitch*pitch),pitch,0);
                        assertEquals(legacyGlide(v,look,control),MovementPolicy.glide(v,look,control).orElse(null));
                    }
        assertTrue(MovementPolicy.glideAllowed(true,true,false,false,false));
        assertFalse(MovementPolicy.glideAllowed(false,true,false,false,false));
        assertFalse(MovementPolicy.glideAllowed(true,false,false,false,false));
        assertFalse(MovementPolicy.glideAllowed(true,true,true,false,false));
        assertFalse(MovementPolicy.glideAllowed(true,true,false,true,false));
        assertFalse(MovementPolicy.glideAllowed(true,true,false,false,true));
        assertEquals(java.util.Set.of(VirtualElytraPolicy.NEWBIE),VirtualElytraPolicy.sources(true,false,false,true,false,false));
        assertEquals(java.util.Set.of(VirtualElytraPolicy.MONK),VirtualElytraPolicy.sources(true,false,false,false,true,true));
        assertTrue(VirtualElytraPolicy.sources(true,false,false,false,true,false).isEmpty());
    }

    @Test void gazeCadenceTargetThresholdAndUndeadFallback(){
        var p=WitheringStarePolicy.decode(parse("withering_stare",",\"target\":\"#minecraft:undead\""));
        assertEquals("#minecraft:undead",p.selector());
        assertTrue(p.due(20));assertFalse(p.due(19));
        assertEquals(400,p.initialDistanceSquared());
        assertFalse(WitheringStarePolicy.nearer(.099,400));
        assertTrue(WitheringStarePolicy.nearer(.1,400));
        assertFalse(WitheringStarePolicy.nearer(400,400));
        assertFalse(WitheringStarePolicy.aimed(.9849));
        assertTrue(WitheringStarePolicy.aimed(.985));
        assertTrue(WitheringStarePolicy.fallbackDamage(false,true));
        assertFalse(WitheringStarePolicy.fallbackDamage(true,true));
        assertFalse(WitheringStarePolicy.fallbackDamage(false,false));
    }
}
