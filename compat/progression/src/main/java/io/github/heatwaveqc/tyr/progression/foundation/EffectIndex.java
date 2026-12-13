package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/** Immutable structural index built once per accepted reload. No player state or eligibility cache. */
public final class EffectIndex {
    public record Candidate(Definition.Skill skill,Definition.Effect effect,int index,String id){}
    public record PathEffects(Definition.Path path,List<Candidate> effects){
        public PathEffects{effects=List.copyOf(effects);}
    }
    private final List<PathEffects> all;
    private final Map<String,List<PathEffects>> types,routes;
    private EffectIndex(List<PathEffects> all,Map<String,List<PathEffects>> types,Map<String,List<PathEffects>> routes){
        this.all=List.copyOf(all);this.types=freeze(types);this.routes=freeze(routes);
    }
    private static Map<String,List<PathEffects>> freeze(Map<String,List<PathEffects>> input){
        var out=new HashMap<String,List<PathEffects>>();
        input.forEach((key,value)->out.put(key,List.copyOf(value)));
        return Map.copyOf(out);
    }
    public static EffectIndex build(Map<String,Definition.Path> paths,Function<String,String> routeOfType){
        Objects.requireNonNull(routeOfType);
        return buildMulti(paths,type->{String route=routeOfType.apply(type);return route==null?Set.of():Set.of(route);});
    }
    public static EffectIndex buildMulti(Map<String,Definition.Path> paths,Function<String,Set<String>> routesOfType){
        Objects.requireNonNull(routesOfType);
        var all=new ArrayList<PathEffects>();
        var types=new HashMap<String,List<PathEffects>>();
        var routes=new HashMap<String,List<PathEffects>>();
        // Match the caller's published path order and each skill/effect position.
        for(var path:paths.values()){
            var candidates=new ArrayList<Candidate>();
            var perType=new HashMap<String,List<Candidate>>();
            var perRoute=new HashMap<String,List<Candidate>>();
            for(var skill:path.skills())for(int i=0;i<skill.effects().size();i++){
                var effect=skill.effects().get(i);
                var candidate=new Candidate(skill,effect,i,path.id().replace(':','/')+"/"+skill.id().replace(':','/')+"/"+i);
                candidates.add(candidate);
                perType.computeIfAbsent(effect.type(),k->new ArrayList<>()).add(candidate);
                for(String route:routesOfType.apply(effect.type()))
                    perRoute.computeIfAbsent(route,k->new ArrayList<>()).add(candidate);
            }
            if(!candidates.isEmpty())all.add(new PathEffects(path,candidates));
            perType.forEach((key,value)->types.computeIfAbsent(key,k->new ArrayList<>()).add(new PathEffects(path,value)));
            perRoute.forEach((key,value)->routes.computeIfAbsent(key,k->new ArrayList<>()).add(new PathEffects(path,value)));
        }
        return new EffectIndex(all,types,routes);
    }
    public List<PathEffects> all(){return all;}
    public List<PathEffects> type(String type){return types.getOrDefault(type,List.of());}
    public List<PathEffects> route(String route){return routes.getOrDefault(route,List.of());}
}
