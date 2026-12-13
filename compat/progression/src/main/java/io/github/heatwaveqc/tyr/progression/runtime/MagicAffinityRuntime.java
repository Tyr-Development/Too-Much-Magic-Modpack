package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityEffect;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import net.minecraft.server.level.ServerPlayer;
import java.util.Set;
import java.util.ArrayList;

/** Native action adapters own attribution and choose a single potency boundary.
 * General personal potency and matching affinity contributions are additive before
 * the one magnitude application. No separate generic damage multiplier. */
public final class MagicAffinityRuntime {
    private MagicAffinityRuntime(){}
    public static double potency(ServerPlayer p,Set<String> tags,double nativeValue){
        return apply(p,null,tags,nativeValue);
    }
    private static double apply(ServerPlayer p,String verifiedProvider,Set<String> tags,double nativeValue){
        if(p==null||!MxpPlayerPolicy.eligible(p)||NewbieMode.isNewbie(p))return nativeValue;
        var contributions=new ArrayList<MagicAffinityMath.Contribution>();
        for(var a:EffectRuntime.active(p)){
            var effect=a.effect();
            if(effect.type().equals("magic_personal_spell_potency")&&verifiedProvider!=null&&
                verifiedProvider.equals(effect.selector())){
                contributions.add(new MagicAffinityMath.Contribution("",a.rank()*effect.amountPerRank()));
            }else if(effect.type().equals("magic_affinity_potency")){
                var spec=MagicAffinityEffect.read(effect);
                var match=MagicAffinityMath.classify(tags,spec.favorable(),spec.opposed());
                double signed=a.rank()*MagicAffinityMath.contribution(match,spec.favoredRate(),spec.opposedRate(),spec.neutralRate());
                contributions.add(new MagicAffinityMath.Contribution(spec.maximumGroup(),signed));
            }
        }
        return MagicAffinityMath.apply(nativeValue,MagicAffinityMath.combine(contributions));
    }
    public static double potency(ServerPlayer p,String verifiedProvider,Iterable<MagicAffinityCatalog.Action> actions,double nativeValue){
        if(verifiedProvider==null||verifiedProvider.isBlank()||actions==null)return nativeValue;
        var actual=new ArrayList<MagicAffinityCatalog.Action>();
        for(var action:actions)if(action!=null)actual.add(action);
        if(actual.isEmpty())return nativeValue;
        return apply(p,verifiedProvider,MagicAffinityRegistry.tagsForProvider(verifiedProvider,actual),nativeValue);
    }
}
