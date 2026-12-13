package io.github.heatwaveqc.tyr.progression.data.schema;

import io.github.heatwaveqc.tyr.progression.data.ElixirSpec;
import io.github.heatwaveqc.tyr.progression.data.PermanentBuffSpec;
import java.util.Set;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import static io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.*;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.bounded;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.scoped;

/** Schema contracts for existing native services; does not introduce new event handlers. */
final class CombatStatusSchemas {
    private CombatStatusSchemas(){}
    static void register(SpecializedSchemas.Builder catalog){
        catalog.add(true,false,CapabilityContext.FORM_MELEE,fx->{
            bounded(fx.amountPerRank(),0,1000);
            if(!fx.damageTag().matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")||!fx.attribute().isEmpty()||fx.params().containsKey("trial_milestone"))
                throw new IllegalArgumentException("Scoped armor pierce requires explicit source ID/tag");
        },"scoped_armor_pierce");
        catalog.add(false,false,fx->{
            bounded(fx.amountPerRank(),0,1);
            if(!fx.damageTag().matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Post-armor reduction requires explicit damage type ID/tag");
        },"post_armor_damage_reduction");
        catalog.add(true,true,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.5);
            if(!fx.weapon().equals("minecraft:crossbow")||!fx.selector().equals("minecraft:arrow"))
            throw new IllegalArgumentException("Native ammo conservation currently supports vanilla crossbow and plain arrow only");
        },"ammo_conservation");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,4);integer(p,"idle_ticks",40,1,1200);integer(p,"amplifier",0,0,3);
        },"attack_idle_resistance");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,1,64);if(fx.selector().isEmpty())throw new IllegalArgumentException("Danger Sense requires an explicit target or wildcard");integer(p,"alert_cooldown_ticks",100,20,1200);
        },"danger_sense");
        catalog.add(false,false,fx->{
            bounded(fx.amountPerRank(),0,1);integer(fx.params(),"cooldown_ticks",20,1,1200);
        },"dodge_counter");
        catalog.add(false,false,CapabilityContext.AUTOMATIC,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,20);
        },"virtual_protection");
        catalog.add(false,false,CapabilityContext.AUTOMATIC,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,3);
        },"soul_step");
        catalog.add(false,false,CapabilityContext.AUTOMATIC,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,16);scoped(fx);
            if(!fx.emptyHand())throw new IllegalArgumentException("Flying kick requires empty hand");
            number(p,"base_radius",0,0,16);
            number(p,"min_clearance",1,1,4);
        },"flying_kick");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0.01,100);scoped(fx);
            if(!fx.emptyHand())throw new IllegalArgumentException("Elemental chain requires empty hand");
            number(p,"radius",6,1,8);integer(p,"max_targets",8,1,16);
            number(p,"min_charge",0.98,0.5,1);
        },"elemental_chain");
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,1,60);scoped(fx);
            if(!fx.emptyHand())throw new IllegalArgumentException("Stunning strike requires empty hand");
            number(p,"chance",1,0,1);integer(p,"recovery_ticks",100,20,1200);
        },"stunning_strike");
        catalog.add(false,false,CapabilityContext.OWNED_TOGGLE,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,1);
        },"wall_climbing");
        catalog.add(false,false,CapabilityContext.STANDALONE_TOGGLE,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);integer(p,"aggro_radius",64,8,96);
        },"feign_death");
        catalog.add(false,false,CapabilityContext.AUTOMATIC,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);bool(p,"allow_player_projectiles",false);bool(p,"allow_ownerless",true);
        },"projectile_return");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.95);scoped(fx);if(!fx.selector().matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Exact status ID required");
        },"status_duration_reduction");
        catalog.add(false,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.25);
            if (!fx.selector().isEmpty() && !fx.selector().equals("*") &&
            !fx.selector().matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Beneficial effect duration needs wildcard or exact effect ID");
        },"beneficial_duration_bonus");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,.000001,1);integer(p,"cooldown_ticks",1200,20,72000);
        },"lethal_rescue");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            if(!p.getOrDefault("effect","").matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Immunity requires an exact effect ID");
            bool(p,"harmful_only",true);
        },"status_immunity");
    }
}
