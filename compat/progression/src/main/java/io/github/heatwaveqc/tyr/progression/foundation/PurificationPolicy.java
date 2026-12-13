package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.HashSet;
import java.util.Set;

/** Reload-compiled purification configuration, preserving the historical schema. */
public record PurificationPolicy(int intervalTicks,Set<String> excluded) {
    public PurificationPolicy { excluded=Set.copyOf(excluded); }
    public static PurificationPolicy decode(Definition.Effect effect) {
        var params=effect.params();
        int interval=MechanicalSpec.integer(params,"interval_ticks",10,1,1200);
        var ids=new HashSet<String>();
        String raw=params.getOrDefault("exclude_effects","");
        if(!raw.isEmpty())for(String entry:raw.split(",",-1)) {
            if(!entry.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Invalid purification exclusion");
            ids.add(entry);
        }
        return new PurificationPolicy(interval,ids);
    }
    public boolean due(int tick){return tick%intervalTicks==0;}
    public boolean removes(String id,boolean harmful,boolean protectedOrdeal){
        return harmful&&!protectedOrdeal&&!id.isEmpty()&&!excluded.contains(id);
    }
}
