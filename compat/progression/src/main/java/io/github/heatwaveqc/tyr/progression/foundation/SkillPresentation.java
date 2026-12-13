package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.*;

/** Presentation-only decisions. Never grants ownership or purchase eligibility. */
public final class SkillPresentation {
    private SkillPresentation() {}
    public enum State { LOCKED, AVAILABLE, IN_PROGRESS, MASTERED }
    public static State state(int owned,int maximum,boolean buyable){
        if(maximum>0&&owned>=maximum)return State.MASTERED;
        if(owned>0)return State.IN_PROGRESS;
        return buyable?State.AVAILABLE:State.LOCKED;
    }
    /** Only server-projected active paths may be selected; empty is an explicit empty view. */
    public static String activePath(List<String> active,String requested){
        return active.contains(requested)?requested:active.isEmpty()?"":active.getFirst();
    }
    public record Choice(String id,String group,int owned,List<String> required,List<String> alternatives) {}
    /** Hide only unowned nodes excluded by a committed choice and its strictly impossible descendants. */
    public static Set<String> hiddenChoices(List<Choice> nodes){
        var selected=new HashMap<String,Set<String>>();
        for(var node:nodes)if(!node.group().isEmpty()&&node.owned()>0)
            selected.computeIfAbsent(node.group(),k->new HashSet<>()).add(node.id());
        var hidden=new HashSet<String>();
        for(var node:nodes)if(node.owned()==0&&selected.containsKey(node.group())
            &&!selected.get(node.group()).contains(node.id()))hidden.add(node.id());
        boolean changed;
        do {
            changed=false;
            for(var node:nodes)if(node.owned()==0&&!hidden.contains(node.id())
                &&(node.required().stream().anyMatch(hidden::contains)
                ||!node.alternatives().isEmpty()&&node.alternatives().stream().allMatch(hidden::contains)))
                changed|=hidden.add(node.id());
        }while(changed);
        return Set.copyOf(hidden);
    }
}
