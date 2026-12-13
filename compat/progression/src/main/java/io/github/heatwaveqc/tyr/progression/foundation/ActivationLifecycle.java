package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;

/** Trusted effect-owned activation hooks, independent of native event classes.
 * Resolve in skill effect order, at most once per registered type.
 * The host owns authorization, state writes and lifecycle timing. */
public final class ActivationLifecycle<P>{
    public interface Hooks<P>{
        default boolean mayStart(P player){return true;}
        default boolean sessionBound(){return false;}
        default void changed(P player){}
    }
    private final Map<String,Hooks<P>> hooks=new LinkedHashMap<>();
    public void register(String type,Hooks<P> hook){
        if(type==null||type.isBlank()||hooks.putIfAbsent(type,Objects.requireNonNull(hook))!=null)
            throw new IllegalArgumentException("Invalid or duplicate activation hook "+type);
    }
    public List<Hooks<P>> forSkill(Definition.Skill skill){
        if(skill==null)return List.of();
        var seen=new HashSet<String>();var selected=new ArrayList<Hooks<P>>();
        for(var effect:skill.effects()){
            var hook=hooks.get(effect.type());
            if(hook!=null&&seen.add(effect.type()))selected.add(hook);
        }
        return List.copyOf(selected);
    }
    public boolean mayStart(P player,Definition.Skill skill){
        for(var hook:forSkill(skill))if(!hook.mayStart(player))return false;
        return true;
    }
    public boolean sessionBound(Definition.Skill skill){
        for(var hook:forSkill(skill))if(hook.sessionBound())return true;
        return false;
    }
    public void changed(P player,Definition.Skill skill){
        for(var hook:forSkill(skill))hook.changed(player);
    }
}
