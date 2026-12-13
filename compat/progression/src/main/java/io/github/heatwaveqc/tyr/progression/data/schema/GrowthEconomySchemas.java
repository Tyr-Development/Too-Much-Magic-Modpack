package io.github.heatwaveqc.tyr.progression.data.schema;

import io.github.heatwaveqc.tyr.progression.data.ElixirSpec;
import io.github.heatwaveqc.tyr.progression.data.PermanentBuffSpec;
import java.util.Set;
import static io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.*;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.bounded;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.scoped;

/** Schema contracts for existing native services; does not introduce new event handlers. */
final class GrowthEconomySchemas {
    private GrowthEconomySchemas(){}
    static void register(SpecializedSchemas.Builder catalog){
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,2);bool(p,"gold_recipes",false);
        },"food_efficiency");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,2);
        },"vanilla_xp_bonus");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);bool(p,"alarm_protection",true);
        },"piglin_kinship");
        catalog.add(false,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,1);
        },"fire_immunity");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);scoped(fx);bool(p,"gold_recipes",false);bool(p,"lava_caught",false);bool(p,"drink_permission",false);bool(p,"baseline_alcohol",false);
        },"food_restriction");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();String type=fx.type();
            bounded(a,0,1);if(type.equals("ore_practice"))scoped(fx);
            if(!p.getOrDefault("event","").matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Explicit practice event ID required");
        },"ore_practice","lava_fishing_practice");
        catalog.add(false,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.02);
            if(!fx.selector().isEmpty()&&!fx.selector().equals("tyr_progression:mxp"))
            throw new IllegalArgumentException("Growth reduction applies only to global MXP");
        },"xp_growth_reduction");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,2);
            if(!fx.selector().matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||fx.selector().equals("tyr_progression:mxp"))
            throw new IllegalArgumentException("Native XP bonus requires explicit non-MXP system");
        },"experience_gain_bonus");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,4);
            if(bool(fx.params(),"all_animals",false)){
                if(!fx.selector().equals("*"))throw new IllegalArgumentException("All animals requires wildcard");
            }else scoped(fx);
        },"breeding_cooldown","baby_growth");
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1); scoped(fx); integer(p,"extra_stages",1,1,3);
        },"bonemeal_growth");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.95);
            if(!Set.of("ars_nouveau:spell","irons_spellbooks:spell","psi:cad_cast").contains(fx.selector()))
            throw new IllegalArgumentException("Unknown committed cost adapter");
        },"magic_cost_discount");
        catalog.add(true,false,fx->{
            bounded(fx.amountPerRank(),0,1);
            if(!fx.selector().matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Magic modifier requires an exact provider/action ID");
        },"magic_resource_capacity","magic_resource_recovery","magic_potency",
            "magic_cast_time_reduction","magic_cooldown_reduction");
        catalog.add(false,false,fx->io.github.heatwaveqc.tyr.progression.data.MagicAffinityEffect.read(fx),"magic_affinity_potency");
        catalog.add(false,false,fx->{
            bounded(fx.amountPerRank(),0,1);
            if(!fx.selector().matches("[a-z0-9_.-]+")||!fx.attribute().isEmpty()||
                !fx.weapon().isEmpty()||!fx.damageTag().isEmpty())
                throw new IllegalArgumentException("Personal spell potency needs exact provider mod ID");
        },"magic_personal_spell_potency");
        catalog.add(false,false,fx->{
            var p=fx.params();
            bounded(fx.amountPerRank(),0,1);number(p,"recharge_fraction",.05,.000001,1);
            integer(p,"after_damage_ticks",100,0,72000);
            String priority=p.getOrDefault("payer_priority","irons_spellbooks:mana,mahoutsukai:personal_mana,psi:personal");
            var ids=java.util.List.of(priority.split(",",-1));
            if(ids.size()>32||new java.util.HashSet<>(ids).size()!=ids.size()
                ||ids.stream().anyMatch(id->!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")))
                throw new IllegalArgumentException("Invalid shield payer priority");
        },"rechargeable_resource_shield");
    }
}
