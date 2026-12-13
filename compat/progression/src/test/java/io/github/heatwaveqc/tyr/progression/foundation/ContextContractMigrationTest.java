package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.data.FormEffectSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ContextContractMigrationTest {
    private static String json(String effects,String activation){
        return "{\"schema\":1,\"rank_xp\":[0],\"skills\":[{\"id\":\"fixture:skill\","+activation+"\"effects\":["+effects+"]}]}";
    }
    private static void parse(String effect,String activation){
        PathJson.read("fixture:path",JsonParser.parseString(json(effect,activation)).getAsJsonObject());
    }
    private static String fx(String type){return "{\"type\":\""+type+"\"}";}
    private static final String TOGGLE="\"activation\":{\"mode\":\"toggle\"},";
    private static final String EXCLUSIVE="\"activation\":{\"mode\":\"toggle\",\"exclusive_group\":\"fixture:tools\"},";
    private static final String TIMED="\"activation\":{\"mode\":\"timed\",\"duration_ticks\":20},";
    @Test void automaticAndToggleContractsRetainBaseline(){
        for(String type:List.of("projectile_return","direct_dodge","virtual_protection","soul_step")){
            assertDoesNotThrow(()->parse(fx(type),""));
            assertThrows(IllegalArgumentException.class,()->parse(fx(type),TOGGLE));
        }
        String kick="{\"type\":\"flying_kick\",\"target\":\"fixture:mob\",\"empty_hand\":true}";
        assertDoesNotThrow(()->parse(kick,""));assertThrows(IllegalArgumentException.class,()->parse(kick,TOGGLE));
        assertDoesNotThrow(()->parse(fx("feign_death"),TOGGLE));
        assertThrows(IllegalArgumentException.class,()->parse(fx("feign_death"),EXCLUSIVE));
        assertThrows(IllegalArgumentException.class,()->parse(fx("feign_death"),TIMED));
        assertDoesNotThrow(()->parse(fx("wall_climbing"),TOGGLE));
        assertDoesNotThrow(()->parse(fx("wall_climbing"),EXCLUSIVE));
        assertThrows(IllegalArgumentException.class,()->parse(fx("wall_climbing"),""));
        assertThrows(IllegalArgumentException.class,()->parse(fx("wall_climbing"),TIMED));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"wall_climbing\",\"params\":{\"passive\":true}}",TOGGLE));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"feign_death\",\"params\":{\"passive\":true}}",TOGGLE));
    }
    @Test void exclusiveToolActivationIsNotAnOrdinaryToggle(){
        for(String effect:List.of(
            "{\"type\":\"tool_form\",\"target\":\"#fixture:wood\",\"empty_hand\":true,\"params\":{\"form\":\"axe\"}}",
            "{\"type\":\"virtual_silk_touch\",\"target\":\"#fixture:ores\",\"empty_hand\":true}")){
            assertDoesNotThrow(()->parse(effect,EXCLUSIVE));
            assertThrows(IllegalArgumentException.class,()->parse(effect,TOGGLE));
            assertThrows(IllegalArgumentException.class,()->parse(effect,""));
            assertThrows(IllegalArgumentException.class,()->parse(effect,TIMED));
        }
    }
    @Test void nativePermissionBaselineAndProvenance(){
        var reg=EffectHandlers.registry();
        for(String id:List.of("melee_bonus","backstab"))
            assertEquals(CapabilityContext.NativeAttack.MELEE_ONLY,reg.context(id).attack());
        for(String id:List.of("damage_bonus","status_on_hit","heal_on_hit","heal_on_kill","critical_hit","hit_streak","damage_at_low_health"))
            assertEquals(CapabilityContext.NativeAttack.SOURCE_AWARE,reg.context(id).attack());
        assertTrue(reg.context("break_speed").nativeMining());
        for(String id:List.of("attribute","magnet","direct_dodge","harvest_tier","status_on_hurt","heal_on_kill","virtual_silk_touch"))
            assertFalse(reg.context(id).nativeMining());
        for(String id:List.of("attribute","magnet","direct_dodge","harvest_tier","status_on_hurt","break_speed"))
            assertEquals(CapabilityContext.NativeAttack.NONE,reg.context(id).attack());
        String bite="{\"type\":\"damage_bonus\",\"damage_tag\":\"minecraft:player_attack\",\"params\":{\"native_attack\":\"jawr_bite\",\"delivery\":\"any\"}}";
        assertDoesNotThrow(()->parse(bite,""));
        assertThrows(IllegalArgumentException.class,()->parse(bite.replace("damage_bonus","melee_bonus"),""));
        assertThrows(IllegalArgumentException.class,()->parse(bite.replace("minecraft:player_attack","minecraft:magic"),""));
        assertThrows(IllegalArgumentException.class,()->parse(bite.replace("damage_bonus","direct_dodge"),""));
        assertDoesNotThrow(()->parse("{\"type\":\"break_speed\",\"params\":{\"native_mining\":\"dragon_claw\"}}",""));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"harvest_tier\",\"params\":{\"native_mining\":\"dragon_claw\"}}",""));
    }
    @Test void newTrustedCapabilityCanDeclareContextWithoutEditingParserOrDispatcher(){
        var reg=new CapabilityRegistry<String>(id->false,e->{});
        reg.registerCapability("fixture:form",new CapabilityRegistry.Capability<String,String>(){
            public String decode(Definition.Effect e){return e.params().get("native_attack");}
            public String bind(String value){return value;}
            public CapabilityContext context(){
                return new CapabilityContext(CapabilityContext.Activation.OWNED_TOGGLE,CapabilityContext.NativeAttack.SOURCE_AWARE,false);
            }
        });
        String effect="{\"type\":\"fixture:form\",\"damage_tag\":\"dragonsurvival:forest_breath\",\"params\":{\"native_attack\":\"dragon_breath\",\"delivery\":\"any\"}}";
        var candidate=reg.beginCompilation();
        var path=PathJson.read("fixture:path",JsonParser.parseString(json(effect,TOGGLE)).getAsJsonObject(),candidate);
        var compiled=candidate.finish();var observed=new ArrayList<String>();
        var fx=path.skills().getFirst().effects().getFirst();
        compiled.dispatch(List.of(new CapabilityRegistry.RankedEffect(){
            public Definition.Effect effect(){return fx;}public int rank(){return 1;}
        }),(h,e,r)->observed.add(h));
        assertEquals(List.of("dragon_breath"),observed);
        for(String invalid:List.of(json(effect,""),json(effect,TIMED),
            json(effect.replace("forest_breath","unverified"),TOGGLE),
            json(effect.replace("\"any\"","\"melee\""),TOGGLE)))
            assertThrows(IllegalArgumentException.class,()->PathJson.read("fixture:path",JsonParser.parseString(invalid).getAsJsonObject(),reg.beginCompilation()));
        reg.register("fixture:ordinary","ordinary");
        assertThrows(IllegalArgumentException.class,()->PathJson.read("fixture:path",JsonParser.parseString(json(effect.replace("fixture:form","fixture:ordinary"),TOGGLE)).getAsJsonObject(),reg.beginCompilation()));
    }
    @Test void automaticAndOwnedToggleRejectTrialEvenWhenCalledOutsidePathParser(){
        var trial=new Definition.Effect("fixture","","add_value","","","",0,0,false,false,Map.of("trial_milestone","fixture:trial"));
        for(var policy:List.of(CapabilityContext.AUTOMATIC,CapabilityContext.OWNED_TOGGLE,CapabilityContext.STANDALONE_TOGGLE,CapabilityContext.EXCLUSIVE_TOGGLE))
            assertThrows(IllegalArgumentException.class,()->policy.validateSkill(trial,"fixture:skill",false,()->null));
        assertDoesNotThrow(()->CapabilityContext.DEFAULT.validateSkill(trial,"fixture:skill",false,()->{throw new AssertionError("unrestricted must not read activation");}));
    }
}
