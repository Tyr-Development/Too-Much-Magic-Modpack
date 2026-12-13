package io.github.heatwaveqc.tyr.progression.data.schema;

import io.github.heatwaveqc.tyr.progression.data.ElixirSpec;
import io.github.heatwaveqc.tyr.progression.data.PermanentBuffSpec;
import java.util.Set;
import static io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.*;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.bounded;
import static io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.scoped;

/** Schema contracts for existing native services; does not introduce new event handlers. */
final class FormSchemas {
    private FormSchemas(){}
    static void register(SpecializedSchemas.Builder catalog){
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,1);
        },"lich_soul_recovery","lich_soul_capacity","lich_servant_damage");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,16);
        },"lich_servant_capacity");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.25);
        },"lich_soul_treasury");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.5);
        },"lich_servant_protection");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,20);
        },"lich_rescue_heal");
        catalog.add(true,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);integer(p,"duration_ticks",100,1,1200);
        },"lich_rescue_resistance");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,4);
        },"jawr_bat_duration");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,1);
        },"jawr_blood_capacity");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.25);
        },"jawr_blood_thrift");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,1);
        },"jawr_feeding_bonus");
        catalog.add(true,false,fx->{
            double a=fx.amountPerRank();
            bounded(a,0,0.75);
        },"jawr_sun_resistance");
        catalog.add(false,false,fx->{
            var p=fx.params();double a=fx.amountPerRank();
            bounded(a,0,1);
            if(fx.selector().isEmpty()||fx.selector().equals("*"))throw new IllegalArgumentException("Diet permission requires explicit item ID/tag");
            if(!Set.of("recreational_drink","alcohol").contains(p.getOrDefault("category","")))
            throw new IllegalArgumentException("Invalid diet permission category");
        },"diet_permission");
    }
}
