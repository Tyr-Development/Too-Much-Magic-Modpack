package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Existing ordeal configuration; blank completion fields retain their old meaning. */
public record BlindnessOrdealPolicy(String path,String milestone,String killEvent){
    public static BlindnessOrdealPolicy decode(Definition.Effect e){
        var p=e.params();
        return new BlindnessOrdealPolicy(p.getOrDefault("completion_path",""),p.getOrDefault("completion_milestone",""),p.getOrDefault("kill_event",""));
    }
    public boolean hasCompletion(){return !path.isEmpty()&&!milestone.isEmpty();}
    public boolean hasKillEvent(){return !killEvent.isEmpty();}
    public boolean due(int tick){return tick%20==0;}
    public static boolean qualifies(boolean blind,boolean hostile,boolean direct,boolean playerAttack,boolean empty){
        return blind&&hostile&&direct&&playerAttack&&empty;
    }
}
