package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.ReactivePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Immutable bindings; game-specific calls are deferred to execution. */
public final class ReactiveCapabilities {
    private ReactiveCapabilities(){}
    public abstract static class Ranked<C> implements EffectHandlers.Capability<C>{
        @Override public final boolean supportsRankValues(){return true;}
    }
    public static final class StatusHit extends Ranked<ReactivePolicy.Status>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_SOURCE_AWARE;}
        public ReactivePolicy.Status decode(Definition.Effect e){return ReactivePolicy.Status.hit(e);}
        public EffectHandlers.Handler bind(ReactivePolicy.Status c){return new HitBound(c);}
    }
    private record HitBound(ReactivePolicy.Status config) implements EffectHandlers.Handler{
        @Override public void postHit(ServerPlayer p,LivingDamageEvent.Post e,String id,int rank){ReactiveNative.hit(p,e,id,rank,config);}
    }
    public static final class StatusHurt extends Ranked<ReactivePolicy.Hurt>{
        public ReactivePolicy.Hurt decode(Definition.Effect e){return ReactivePolicy.Hurt.decode(e);}
        public EffectHandlers.Handler bind(ReactivePolicy.Hurt c){return new HurtBound(c);}
    }
    private record HurtBound(ReactivePolicy.Hurt config) implements EffectHandlers.Handler{
        @Override public void postHurt(ServerPlayer p,LivingEntity attacker,LivingDamageEvent.Post e,String id,int rank){ReactiveNative.hurt(p,attacker,id,rank,config);}
    }
    public static final class Threshold extends Ranked<ReactivePolicy.Threshold>{
        public ReactivePolicy.Threshold decode(Definition.Effect e){return ReactivePolicy.Threshold.decode(e);}
        public EffectHandlers.Handler bind(ReactivePolicy.Threshold c){return new ThresholdBound(c);}
    }
    private record ThresholdBound(ReactivePolicy.Threshold config) implements EffectHandlers.Handler{
        @Override public void postThreshold(ServerPlayer p,LivingDamageEvent.Post e,String id,int rank){ReactiveNative.threshold(p,e,id,rank,config);}
    }
    public static final class HealHit extends Ranked<ReactivePolicy.Heal>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_SOURCE_AWARE;}
        public ReactivePolicy.Heal decode(Definition.Effect e){return ReactivePolicy.Heal.decode(e,false);}
        public EffectHandlers.Handler bind(ReactivePolicy.Heal c){return new HealHitBound(c);}
    }
    private record HealHitBound(ReactivePolicy.Heal config) implements EffectHandlers.Handler{
        @Override public void postHit(ServerPlayer p,LivingDamageEvent.Post e,String id,int rank){ReactiveNative.heal(p,e.getEntity(),e.getNewDamage(),id,rank,config);}
    }
    public static final class HealKill extends Ranked<ReactivePolicy.Heal>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_SOURCE_AWARE;}
        public ReactivePolicy.Heal decode(Definition.Effect e){return ReactivePolicy.Heal.decode(e,true);}
        public EffectHandlers.Handler bind(ReactivePolicy.Heal c){return new HealKillBound(c);}
    }
    private record HealKillBound(ReactivePolicy.Heal config) implements EffectHandlers.Handler{
        @Override public void postKill(ServerPlayer p,LivingDeathEvent e,String id,int rank){ReactiveNative.heal(p,e.getEntity(),0,id,rank,config);}
    }
    public static final class Counter extends Ranked<ReactivePolicy.Counter>{
        public ReactivePolicy.Counter decode(Definition.Effect e){return ReactivePolicy.Counter.decode(e);}
        public EffectHandlers.Handler bind(ReactivePolicy.Counter c){return new CounterBound(c);}
    }
    private record CounterBound(ReactivePolicy.Counter config) implements EffectHandlers.Handler{
        @Override public void postHurt(ServerPlayer p,LivingEntity attacker,LivingDamageEvent.Post e,String id,int rank){ReactiveNative.counter(p,attacker,e,id,rank,config);}
    }
}
