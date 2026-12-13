package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.*;

/** Server-observed environmental or projectile trial configuration. */
public record ObservedTrialSpec(String milestone,String kind,String dimension,int ticks,
                                double distance,double lookCosine,double radius,String shooter,int strikes) {
    public ObservedTrialSpec(String milestone,String kind,String dimension,int ticks,double distance,double lookCosine,double radius,String shooter){
        this(milestone,kind,dimension,ticks,distance,lookCosine,radius,shooter,3);
    }
    private static String str(JsonObject j,String k,String def){return j.has(k)?j.get(k).getAsString():def;}
    private static double num(JsonObject j,String k,double def){
        if(!j.has(k))return def;
        var v=j.get(k);
        if(!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException("Expected numeric "+k);
        return v.getAsDouble();
    }
    private static boolean id(String s){return s.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");}
    public ObservedTrialSpec{
        if(!id(milestone)||!(id(dimension)||(Set.of("fire_walk","powder_snow").contains(kind)&&"*".equals(dimension)))||!Set.of("underwater","moon_boat","fire_walk","arrow_dodge","powder_snow","night_lightning","dark_night","lava_submerged","lava_travel").contains(kind)
            ||ticks<1||ticks>72000||!Double.isFinite(distance)||distance<1||distance>1000
            ||!Double.isFinite(lookCosine)||lookCosine<0||lookCosine>1||!Double.isFinite(radius)||radius<1||radius>4
            ||!id(shooter)||strikes<1||strikes>64)throw new IllegalArgumentException("Invalid observed trial");
    }
    /** Explicit wildcard is supported for fire walks and powder snow; existing omitted fields keep their old scope. */
    public boolean matchesDimension(String actual) {
        return dimension.equals("*") || dimension.equals(actual);
    }
    public static List<ObservedTrialSpec> parse(JsonObject raw,Definition.Path path){
        if(!raw.has("milestones"))return List.of();
        var out=new ArrayList<ObservedTrialSpec>();
        for(var e:raw.getAsJsonArray("milestones")){
            var j=e.getAsJsonObject();String mid=str(j,"id","");
            var m=path.milestones().stream().filter(x->x.id().equals(mid)).findFirst().orElseThrow();
            boolean observed=m.criteria().stream().anyMatch(c->Set.of("observed_trial","arrow_dodged").contains(c.event()));
            if(observed!=j.has("observed_trial"))throw new IllegalArgumentException("Observed criterion/metadata mismatch");
            if(!observed)continue;
            var o=j.getAsJsonObject("observed_trial");
            if(!Set.of("kind","dimension","ticks","distance","look_cosine","radius","shooter","strikes").containsAll(o.keySet()))
                throw new IllegalArgumentException("Unknown observed trial field");
            String kind=str(o,"kind","");
            boolean arrow=kind.equals("arrow_dodge");
            if(!m.strictOrder()||m.criteria().size()!=1||!m.criteria().getFirst().selector().equals(mid)
                ||!m.criteria().getFirst().event().equals(arrow?"arrow_dodged":"observed_trial")
                ||!arrow&&m.criteria().getFirst().count()!=1)
                throw new IllegalArgumentException("Observed trial requires a strict single criterion targeting itself");
            double ticks=num(o,"ticks",1);
            if(ticks!=Math.rint(ticks)||ticks<1||ticks>72000)throw new IllegalArgumentException("Invalid ticks");
            double strikes=num(o,"strikes",3);
            if(strikes!=Math.rint(strikes)||strikes<1||strikes>64||o.has("strikes")&&!kind.equals("night_lightning"))
                throw new IllegalArgumentException("Invalid strikes");
            if(kind.equals("night_lightning")&&!o.has("strikes")||(kind.equals("underwater")||kind.equals("moon_boat")||kind.equals("powder_snow")||kind.equals("dark_night")||kind.equals("lava_submerged"))&&!o.has("ticks")
                ||(kind.equals("fire_walk")||kind.equals("lava_travel"))&&!o.has("distance"))
                throw new IllegalArgumentException("Observed trial threshold missing");
            out.add(new ObservedTrialSpec(mid,kind,str(o,"dimension","minecraft:overworld"),(int)ticks,
                num(o,"distance",10),num(o,"look_cosine",0.92),num(o,"radius",2.5),str(o,"shooter","minecraft:skeleton"),(int)strikes));
        }
        return List.copyOf(out);
    }
}
