package io.github.heatwaveqc.tyr.progression.data.schema;

import io.github.heatwaveqc.tyr.progression.data.ElixirSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.data.PermanentBuffSpec;
import java.util.Set;
import static io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.*;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.bounded;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.scoped;

/** Schema contracts for existing native services; does not introduce new event handlers. */
final class UtilitySchemas {
    private UtilitySchemas(){}
    private static void companionScope(Definition.Effect fx){
        if(!Set.of("progression","native_or_progression").contains(fx.params().getOrDefault("ownership","progression")))
            throw new IllegalArgumentException("Invalid companion ownership scope");
        if(fx.params().containsKey("basis")&&(!fx.type().equals("companion_damage")||
            !Set.of("hit","native_base").contains(fx.params().get("basis"))))
            throw new IllegalArgumentException("Invalid companion damage basis");
    }
    static void register(SpecializedSchemas.Builder catalog){
        catalog.add(false,false,fx->bounded(fx.amountPerRank(),0,1),"surface_hover","cosmetic_horns","cosmetic_torso","hover_speed");
        catalog.add(false,false,fx->bounded(fx.amountPerRank(),0,8),"charm_range_bonus");
        catalog.add(false,false,fx->bounded(fx.amountPerRank(),0,40),"charm_cooldown_reduction");
        catalog.add(false,false,fx->{bounded(fx.amountPerRank(),0,1);scoped(fx);companionScope(fx);},"companion_damage","companion_health","companion_speed");
        catalog.add(false,false,fx->{bounded(fx.amountPerRank(),0,20);scoped(fx);companionScope(fx);},"companion_armor","companion_regeneration");
        catalog.add(false,false,fx->{
            bounded(fx.amountPerRank(),0,20);integer(fx.params(),"interval_ticks",20,20,200);
        },"saturation_regeneration","periodic_self_damage");
        catalog.add(false,false,fx->{
            bounded(fx.amountPerRank(),0,1);
            if(!fx.selector().matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")||fx.emptyHand()||fx.unarmored())
                throw new IllegalArgumentException("Equipment exclusion requires exact item ID/tag and unconditional owned skill");
        },"equipment_exclusion");
        catalog.add(false,false,fx->{
            bounded(fx.amountPerRank(),0,0);
            if(!fx.attribute().isEmpty()||!fx.weapon().isEmpty()||!fx.damageTag().isEmpty()||fx.params().containsKey("trial_milestone")||
                !fx.selector().matches("#[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Fluid breathing requires a fluid tag");
        },"fluid_breathing");
        catalog.add(false,false,fx->{
            double amount=fx.amountPerRank();
            bounded(amount,1,64);
            if(amount!=Math.rint(amount)||!fx.params().getOrDefault("slot","").matches("[a-z0-9_]{1,64}"))
                throw new IllegalArgumentException("Curios capacity requires an integer increment and exact slot ID");
        },"curio_slot_capacity");
        catalog.add(false,false,fx->{
            PermanentBuffSpec.validate(fx);
        },"permanent_buff");
        catalog.add(false,false,fx->{
            io.github.heatwaveqc.tyr.progression.runtime.charm.CharmPolicy.validate(fx);
        },"charm");
        catalog.add(false,false,fx->{
            io.github.heatwaveqc.tyr.progression.runtime.taming.TamePolicy.validate(fx);
        },"tame");
        catalog.add(false,false,fx->{
            ElixirSpec.read(fx);
        },"personal_elixir");
        catalog.add(false,false,fx->{
            if(fx.tier()<1||fx.tier()>2)throw new IllegalArgumentException("Otherworld sight tier must be 1 or 2");
        },"otherworld_sight");
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,12);scoped(fx);number(p,"speed",1,0.1,1.5);integer(p,"max_targets",4,1,8);
        },"villager_attraction");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);bool(p,"default_enabled",true);
        },"enhanced_night_vision");
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0.1,128);bool(p,"default_enabled",true);
        },"lava_vision");
    }
}
