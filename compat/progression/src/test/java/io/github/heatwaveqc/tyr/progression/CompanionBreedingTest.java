package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.core.ProgressionMath;
import io.github.heatwaveqc.tyr.progression.core.Signal;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.foundation.CompanionBonusPolicy;
import io.github.heatwaveqc.tyr.progression.state.Track;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CompanionBreedingTest {
    @Test void ownershipScopeDoesNotExpandExistingCompanions(){
        assertTrue(CompanionBonusPolicy.scope("progression",false));
        assertFalse(CompanionBonusPolicy.scope("progression",true));
        assertTrue(CompanionBonusPolicy.scope("native_or_progression",false));
        assertTrue(CompanionBonusPolicy.scope("native_or_progression",true));
        assertFalse(CompanionBonusPolicy.scope("unknown",false));
        assertFalse(CompanionBonusPolicy.scope(null,true));
    }
    @Test void baseDamageDoesNotMultiplyEquipmentBonus(){
        for(int i=0;i<=5;i++){
            assertEquals(12+12*i*.2,CompanionBonusPolicy.damage(12,12,0,i*.2),1e-9);
            assertEquals(17+12*i*.2,CompanionBonusPolicy.damage(17,12,0,i*.2),1e-9);
        }
        assertEquals(18,CompanionBonusPolicy.damage(12,12,.5,0));
        assertEquals(0,CompanionBonusPolicy.damage(0,12,0,1));
        assertEquals(12,CompanionBonusPolicy.damage(12,0,0,1));
        assertEquals(12,CompanionBonusPolicy.damage(12,12,Double.NaN,Double.POSITIVE_INFINITY));
    }
    @Test void breedingRequiresDistinctSuccessfulChildReceipts(){
        var path=TestPaths.read("test:forest",JsonParser.parseString("""
            {"schema":1,"rank_xp":[0],"milestones":[{"id":"test:shepherd",
            "criteria":[{"event":"animal_bred","target":"*","count":50}]}]}
            """).getAsJsonObject());
        var initial=Track.empty().joinedAtRankOne(0);
        String key=ProgressionMath.counterKey("test:shepherd",0);
        var child=new Signal("animal_bred","minecraft:cow",Set.of(),new UUID(0,1));
        var first=ProgressionMath.collectMilestoneCriteria(path,initial,child);
        assertEquals(1,first.criterionCount(key));
        assertEquals(first,ProgressionMath.collectMilestoneCriteria(path,first,child));
        assertEquals(first,ProgressionMath.collectMilestoneCriteria(path,first,new Signal("animal_bred","minecraft:cow",Set.of())));
        assertEquals(initial,ProgressionMath.collectMilestoneCriteria(path,initial,new Signal("animal_petted","minecraft:cow",Set.of(),new UUID(0,2))));
        var next=first;
        for(int i=2;i<=50;i++)next=ProgressionMath.collectMilestoneCriteria(path,next,new Signal("animal_bred","minecraft:cow",Set.of(),new UUID(0,i)));
        assertEquals(50,next.criterionCount(key));
        assertEquals(next,ProgressionMath.collectMilestoneCriteria(path,next,new Signal("animal_bred","minecraft:cow",Set.of(),new UUID(0,51))));
        assertEquals(3000,MechanicalSpec.fasterTimer(6000,1));
        assertEquals(12000,MechanicalSpec.fasterTimer(24000,1));
        assertEquals(1,MechanicalSpec.fasterTimer(1,1));
    }
    private static void effect(String fx){
        TestPaths.read("test:skills",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0],\"skills\":[{\"id\":\"test:skill\",\"effects\":["+fx+"]}]}").getAsJsonObject());
    }
    @Test void explicitScopeAndAllAnimalEntitlement(){
        String fx="""
            {"type":"companion_damage","target":"#tyr_progression:woodland_companions","per_rank":0.2,
             "params":{"ownership":"native_or_progression","basis":"native_base"}}
            """;
        assertDoesNotThrow(()->effect(fx));
        assertThrows(IllegalArgumentException.class,()->effect(fx.replace("native_or_progression","any_mob")));
        assertThrows(IllegalArgumentException.class,()->effect(fx.replace("native_base","arbitrary")));
        assertThrows(IllegalArgumentException.class,()->effect(fx.replace("companion_damage","companion_health")));
        String breed="""
            {"type":"breeding_cooldown","target":"*","per_rank":1,"params":{"all_animals":true}}
            """;
        assertDoesNotThrow(()->effect(breed));
        assertDoesNotThrow(()->effect(breed.replace("breeding_cooldown","baby_growth")));
        assertThrows(IllegalArgumentException.class,()->effect(breed.replace("true","false")));
        assertThrows(IllegalArgumentException.class,()->effect(breed.replace("\"*\"","\"minecraft:cow\"")));
    }
}
