package io.github.heatwaveqc.tyr.progression.data.schema;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Immutable schema-only catalog for effects already executed by dedicated native services.
 * One registration owns the ID, rank schedule support, weapon acceptance and validation.
 */
public final class SpecializedSchemas {
    private SpecializedSchemas(){}
    private record Schema(boolean rankValues,boolean weapon,Consumer<Definition.Effect> validator,CapabilityContext context){
        void validate(Definition.Effect fx){
            if(!weapon&&!fx.weapon().isEmpty())throw new IllegalArgumentException("Weapon selector not supported for "+fx.type());
            validator.accept(fx);
        }
    }
    static final class Builder{
        private final Map<String,Schema> entries=new LinkedHashMap<>();
        void add(boolean ranks,boolean weapon,Consumer<Definition.Effect> validator,String... ids){
            add(ranks,weapon,CapabilityContext.DEFAULT,validator,ids);
        }
        void add(boolean ranks,boolean weapon,CapabilityContext context,Consumer<Definition.Effect> validator,String... ids){
            var schema=new Schema(ranks,weapon,java.util.Objects.requireNonNull(validator),java.util.Objects.requireNonNull(context));
            for(String id:ids)if(entries.putIfAbsent(id,schema)!=null)
                throw new IllegalArgumentException("Duplicate effect schema "+id);
        }
    }
    private static final Map<String,Schema> SCHEMAS=build();
    private static Map<String,Schema> build(){
        var catalog=new Builder();
        FormSchemas.register(catalog);
        HarvestSchemas.register(catalog);
        UtilitySchemas.register(catalog);
        GrowthEconomySchemas.register(catalog);
        CombatStatusSchemas.register(catalog);
        return Map.copyOf(catalog.entries);
    }
    public static Set<String> types(){return SCHEMAS.keySet();}
    public static boolean known(String id){return SCHEMAS.containsKey(id);}
    public static void validate(Definition.Effect fx){
        var schema=SCHEMAS.get(fx.type());
        if(schema!=null)schema.validate(fx);
    }
    @FunctionalInterface public interface Registrar{
        void register(String id,boolean rankValues,Consumer<Definition.Effect> validator,CapabilityContext context);
    }
    public static void registerAll(Registrar registrar){
        SCHEMAS.forEach((id,schema)->registrar.register(id,schema.rankValues(),schema::validate,schema.context()));
    }
    static void bounded(double a,double min,double max){
        if(!Double.isFinite(a)||a<min||a>max)throw new IllegalArgumentException("Invalid per_rank");
    }
    static void scoped(Definition.Effect fx){
        if(fx.selector().isEmpty()||fx.selector().equals("*"))throw new IllegalArgumentException("Effect requires explicit target");
    }
}
