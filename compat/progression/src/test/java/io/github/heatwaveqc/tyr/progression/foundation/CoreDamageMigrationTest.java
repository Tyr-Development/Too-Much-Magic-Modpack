package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CoreDamageMigrationTest {
    private static Definition.Effect parse(String fx){
        return PathJson.read("fixture:damage",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject()).skills().getFirst().effects().getFirst();
    }
    @Test void schemasRankValuesAndWeaponCompatibility(){
        var m=CoreDamagePolicy.Melee.decode(parse("{\"type\":\"melee_bonus\",\"weapon\":\"minecraft:stick\",\"rank_values\":[2,5]}").atRank(2));
        assertEquals(5,m.amount(2));
        var r=CoreDamagePolicy.Resistance.decode(parse("{\"type\":\"damage_multiplier\",\"rank_values\":[0.2,1]}").atRank(2));
        assertEquals(0,r.factor(2));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"damage_multiplier\",\"per_rank\":1.01}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"damage_multiplier\",\"rank_values\":[0,2.1]}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"evasion\",\"target\":\"minecraft:zombie\",\"per_rank\":0.1}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"direct_dodge\",\"weapon\":\"minecraft:stick\"}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"direct_dodge\",\"per_rank\":0.76}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"evasion\",\"target\":\"#test:mob\",\"rank_values\":[0.1,0.2]}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"direct_dodge\",\"rank_values\":[0.1,0.2]}"));
    }
    @Test void sourceDeliveryRetainsArrowAndSpecialFormRules(){
        var d=CoreDamagePolicy.SourceDamage.decode(parse("{\"type\":\"damage_bonus\",\"per_rank\":2,\"params\":{\"delivery\":\"arrow\"}}"));
        assertTrue(d.allows(false,true,false));assertFalse(d.allows(true,false,false));assertFalse(d.allows(false,false,false));
        assertTrue(d.allows(false,false,true));assertEquals(4,d.amount(2));
        var any=CoreDamagePolicy.SourceDamage.decode(parse("{\"type\":\"damage_bonus\",\"params\":{\"delivery\":\"any\"}}"));
        assertTrue(any.allows(true,false,false));assertTrue(any.allows(false,true,false));assertFalse(any.allows(false,false,false));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"damage_bonus\",\"params\":{\"delivery\":\"projectile\"}}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"melee_bonus\",\"params\":{\"native_attack\":\"invalid\"}}"));
    }
    @Test void meleeSumAndSourceWritesRemainDifferent(){
        var s=new CoreDamagePolicy.MeleeSettlement();
        assertFalse(s.changes());assertEquals(2000000f,s.amount(2000000));
        s.contribute(7);s.contribute(-3);assertEquals(14f,s.amount(10));
        assertEquals(1000000f,s.amount(1000000));
        float first=CoreDamagePolicy.addSource(10,7);
        assertEquals(17f,CoreDamagePolicy.addSource(first,-3));
        assertEquals(1000000f,CoreDamagePolicy.addSource(999999,7));
        assertEquals(2000000f,CoreDamagePolicy.addSource(2000000,0));
    }
    @Test void dodgeOneCombinedChanceWithStrictBoundary(){
        var e=CoreDamagePolicy.Evasion.decode(parse("{\"type\":\"evasion\",\"target\":\"#test:mob\",\"per_rank\":0.2}"));
        var d=CoreDamagePolicy.Direct.decode(parse("{\"type\":\"direct_dodge\",\"per_rank\":0.2}"));
        var s=new CoreDamagePolicy.DodgeSettlement();
        assertFalse(s.rolls());assertFalse(s.succeeds(0));
        s.contribute(e.chance(2));s.contribute(d.chance(2,false));assertEquals(.4,s.chance(),1e-12);
        s.contribute(d.chance(2,true));assertEquals(.75,s.chance());assertTrue(s.succeeds(.7499));assertFalse(s.succeeds(.75));
    }
    @Test void resistanceKeepsPartialFactorsAndTrueImmunity(){
        var s=new CoreDamagePolicy.ResistanceSettlement();
        assertFalse(s.immune());assertFalse(s.changes());assertEquals(0f,s.amount(0));
        s.contribute(.5);s.contribute(.8);assertEquals(4f,s.amount(10));assertFalse(s.immune());
        assertFalse(s.immune());assertEquals(0f,s.amount(0));
        s.contribute(0);assertTrue(s.immune());assertEquals(0f,s.amount(10));
    }
}
