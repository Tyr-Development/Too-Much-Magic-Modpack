package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import io.github.heatwaveqc.tyr.progression.runtime.SurfaceLeap;
import net.minecraft.server.level.ServerPlayer;

/** Registered action; authoritative native service selects the maximum live height. */
public final class SurfaceLeapCapability implements EffectHandlers.Capability<Boolean>{
    public Boolean decode(Definition.Effect fx){
        double a=fx.amountPerRank();
        if(!Double.isFinite(a)||a<.01||a>16||!fx.selector().isEmpty()||!fx.attribute().isEmpty()
            ||!fx.weapon().isEmpty()||!fx.damageTag().isEmpty()||fx.params().containsKey("trial_milestone"))
            throw new IllegalArgumentException("Surface leap takes a total target height and no target or trial selector");
        return true;
    }
    public boolean supportsRankValues(){return true;}
    public EffectHandlers.Handler bind(Boolean enabled){return new EffectHandlers.Handler(){
        @Override public boolean invoke(ServerPlayer p,Definition.Effect effect,int rank){return SurfaceLeap.request(p);}
    };}
}
