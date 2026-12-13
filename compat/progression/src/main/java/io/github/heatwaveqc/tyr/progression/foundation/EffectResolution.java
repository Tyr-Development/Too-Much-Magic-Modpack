package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.core.ProgressionMath;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import java.util.ArrayList;
import java.util.List;

/** Shared eligibility algorithm, with authoritative player queries provided by the native host.
 * The index contains structure only. Every invocation resolves fresh track, gates and conditions.
 */
public final class EffectResolution {
    private EffectResolution(){}
    public interface Live {
        Track track(String path);
        boolean pathEligible(String path);
        default int effectiveRank(String path,String skill,int owned){return owned;}
        default boolean equipmentAllows(Definition.Skill skill,Definition.Effect effect){return true;}
        boolean hasActivation(String path,String skill);
        boolean activationActive(String path,String skill);
        boolean effectEligible(String path,String skill,int index);
        boolean sprinting();
        boolean sneaking();
        boolean emptyHand();
        boolean unarmored();
    }
    @FunctionalInterface public interface Occurrence<A>{
        A create(String id,Definition.Effect effect,int rank);
    }
    public static <A> List<A> resolve(List<EffectIndex.PathEffects> groups,Live live,Occurrence<A> create){
        var result=new ArrayList<A>();
        for(var group:groups){
            var path=group.path();
            var track=live.track(path.id());
            if(!track.joined()||!live.pathEligible(path.id()))continue;
            for(var candidate:group.effects()){
                var skill=candidate.skill();
                int rank=live.effectiveRank(path.id(),skill.id(),ProgressionMath.effectRank(path,track,skill,candidate.effect()));
                if(rank<1)continue;
                var effect=candidate.effect().atRank(rank);
                if(!live.equipmentAllows(skill,effect))continue;
                if(live.hasActivation(path.id(),skill.id())&&
                    !"true".equals(effect.params().get("passive"))&&!live.activationActive(path.id(),skill.id()))continue;
                if(live.effectEligible(path.id(),skill.id(),candidate.index())&&eligible(live,effect,track))
                    result.add(create.create(candidate.id(),effect,rank));
            }
        }
        return result;
    }
    private static boolean eligible(Live live,Definition.Effect effect,Track track){
        String milestone=effect.params().get("requires_milestone");
        if(milestone!=null&&!track.completed(milestone))return false;
        if("true".equals(effect.params().get("requires_sprinting"))&&!live.sprinting())return false;
        if("true".equals(effect.params().get("requires_not_sneaking"))&&live.sneaking())return false;
        if(effect.emptyHand()&&!live.emptyHand())return false;
        if(effect.unarmored()&&!live.unarmored())return false;
        return true;
    }
}
