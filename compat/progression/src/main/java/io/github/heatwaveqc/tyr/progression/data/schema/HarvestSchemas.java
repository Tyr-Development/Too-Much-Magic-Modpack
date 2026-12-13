package io.github.heatwaveqc.tyr.progression.data.schema;

import io.github.heatwaveqc.tyr.progression.data.ElixirSpec;
import io.github.heatwaveqc.tyr.progression.data.PermanentBuffSpec;
import java.util.Set;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import static io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.*;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.bounded;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.scoped;

/** Schema contracts for existing native services; does not introduce new event handlers. */
final class HarvestSchemas {
    private HarvestSchemas(){}
    static void register(SpecializedSchemas.Builder catalog){
        catalog.add(true,false,CapabilityContext.FORM_MINING,fx->{
            bounded(fx.amountPerRank(),0,1000);
            if(!fx.selector().matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")||!fx.attribute().isEmpty()||!fx.damageTag().isEmpty()||fx.params().containsKey("trial_milestone"))
                throw new IllegalArgumentException("Flat mining speed requires explicit block ID/tag and no trial selector");
            if(fx.params().containsKey("native_mining")&&!fx.params().get("native_mining").equals("dragon_claw"))
                throw new IllegalArgumentException("Flat native mining currently requires the Dragon claw context");
        },"break_speed_flat");
        catalog.add(false,false,fx->{
            bounded(fx.amountPerRank(),0,0);
            if(!fx.attribute().isEmpty()||!fx.weapon().isEmpty()||!fx.damageTag().isEmpty()||fx.params().containsKey("trial_milestone")||
                !fx.selector().matches("\\*|#?[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Harvest routing requires a block ID/tag or explicit wildcard");
        },"harvest_to_inventory");
        catalog.add(true,true,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,16);scoped(fx);if(fx.weapon().isEmpty()&&!fx.emptyHand()||fx.weapon().equals("*"))throw new IllegalArgumentException("Vein mining needs a scoped tool or empty hand");
            integer(p,"radius",6,1,8);integer(p,"max_blocks",16,1,32);integer(p,"cooldown_ticks",20,5,200);bool(p,"sneak_only",true);
        },"vein_mining");
        catalog.add(false,false,fx->{
            scoped(fx);if(!fx.emptyHand()||fx.tier()!=2)throw new IllegalArgumentException("Otherworld harvest requires scoped empty-hand tier 2");
        },"otherworld_harvest");
        catalog.add(true,true,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,3);scoped(fx);
            if(fx.weapon().isEmpty()&&!fx.emptyHand()||fx.weapon().equals("*"))
            throw new IllegalArgumentException("Radial mining needs a scoped tool or empty hand");
            integer(p,"max_radius",3,1,3);number(p,"hardness_multiplier",3,1,3);
            bool(p,"grounded_wall_anchor",false);
            integer(p,"cooldown_ticks",20,5,200);bool(p,"sneak_only",true);
        },"radial_mining");
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,12);scoped(fx);integer(p,"interval_ticks",60,40,200);integer(p,"max_targets",8,1,16);
        },"ore_sense");
        catalog.add(false,false,fx->{
            var p=fx.params();bounded(fx.amountPerRank(),0,1);number(p,"floor",0,1,2000000);
            if(!fx.emptyHand()||!fx.unarmored()||!fx.selector().matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")
                ||!p.getOrDefault("tool","").matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Native speed floor requires unarmored fist, scoped block and tool");
        },"native_speed_floor");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules.validateExclusions(p.getOrDefault("exclude_selectors",""));
            bounded(a,0,1);
            if(!fx.emptyHand()||fx.selector().isEmpty()
            ||!p.getOrDefault("tool","").matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Native harvest requires empty hand, block selector and exact representative tool ID");
        },"native_harvest");
        catalog.add(false,false,CapabilityContext.EXCLUSIVE_TOGGLE,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,1);
            if(!fx.emptyHand()||fx.selector().isEmpty())
            throw new IllegalArgumentException("Silk Touch requires empty hand and explicit block selector");
        },"virtual_silk_touch");
        catalog.add(false,false,CapabilityContext.EXCLUSIVE_TOGGLE,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);
            if(!fx.emptyHand()||fx.selector().isEmpty()
            ||!Set.of("axe","shovel","hoe","shears").contains(p.getOrDefault("form","")))
            throw new IllegalArgumentException("Tool form requires empty hand, block selector and supported form");
            String entity=p.getOrDefault("entity_target","");
            if(!entity.isEmpty()&&(!p.get("form").equals("shears")
            ||!entity.matches("(#?[a-z0-9_.-]+:[a-z0-9_./-]+|\\*)")))
            throw new IllegalArgumentException("Only shears can define an entity selector");
        },"tool_form");
        catalog.add(false,true,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,1);scoped(fx);
            if(fx.weapon().isEmpty()||fx.weapon().equals("*")||fx.tier()<1||fx.tier()>3)
            throw new IllegalArgumentException("Held harvest permission needs scoped weapon and vanilla tier");
        },"held_harvest_tier");
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,32);scoped(fx);if(!Set.of("mainhand","offhand","armor","equipped").contains(p.getOrDefault("slot","equipped")))throw new IllegalArgumentException("Invalid wear slot");integer(p,"max_total",32,1,64);
        },"virtual_unbreaking");
        catalog.add(true,true,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);number(p,"chance",1,0,1);
            if(fx.selector().isEmpty()||fx.selector().equals("*"))
            throw new IllegalArgumentException("Drop bonus requires scoped target");
        },"crop_bonus","ordinary_drop_bonus");
        catalog.add(false,true,fx->{
            var p=fx.params();bounded(fx.amountPerRank(),0,10);number(p,"max_bonus",5,0,10);scoped(fx);
            if(!fx.selector().matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")||!p.getOrDefault("produce","").matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Harvest yield requires explicit crop and produce ID/tag");
        },"harvest_yield");
        catalog.add(true,true,CapabilityContext.FORM_MINING,HarvestSchemas::virtualEnchantment,"virtual_fortune");
        catalog.add(true,true,HarvestSchemas::virtualEnchantment,"virtual_looting");
    }
    private static void virtualEnchantment(io.github.heatwaveqc.tyr.progression.model.Definition.Effect fx){
            var p=fx.params();double a=fx.amountPerRank();String type=fx.type();
            bounded(a,0,32);integer(p,"max_total",8,1,32);
            boolean universal=bool(p,"all_living",false);
            if(universal&&(!type.equals("virtual_looting")||!fx.selector().equals("*")||!fx.weapon().equals("*")||fx.emptyHand()))
                throw new IllegalArgumentException("Universal Looting requires explicit wildcard living target and weapon");
            if(!universal&&(fx.selector().isEmpty()||fx.selector().equals("*")))
                throw new IllegalArgumentException("Virtual enchantment requires a scoped target");
            boolean nativeMining=type.equals("virtual_fortune")&&p.containsKey("native_mining");
            if(nativeMining&&(fx.emptyHand()||!fx.weapon().isEmpty()&&!fx.weapon().equals("*")))
                throw new IllegalArgumentException("Native Fortune uses authoritative claw context, not held weapon or empty hand");
            if(!nativeMining&&fx.weapon().isEmpty()&&!fx.emptyHand())
                throw new IllegalArgumentException("Virtual enchantment requires weapon or empty hand condition");
            if(p.containsKey("mode_key")!=p.containsKey("mode_value"))
            throw new IllegalArgumentException("Mode restriction needs both key and value");
            if(p.containsKey("mode_key") &&
            (!type.equals("virtual_fortune") || !p.get("mode_key").matches("[a-z0-9_.-]+:[a-z0-9_./-]+") ||
            !p.get("mode_value").matches("[a-z0-9_-]{1,40}")))
            throw new IllegalArgumentException("Invalid virtual Fortune mode restriction");
    }
}
