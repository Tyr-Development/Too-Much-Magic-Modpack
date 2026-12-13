package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.OffensivePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class OffensiveCapabilities {
    private OffensiveCapabilities(){}
    public abstract static class Ranked<C> implements EffectHandlers.Capability<C>{
        @Override public final boolean supportsRankValues(){return true;}
    }
    public static final class Critical extends Ranked<OffensivePolicy.Critical>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_SOURCE_AWARE;}
        public OffensivePolicy.Critical decode(Definition.Effect e){return OffensivePolicy.Critical.decode(e);}
        public EffectHandlers.Handler bind(OffensivePolicy.Critical c){return new CriticalBound(c);}
    }
    private record CriticalBound(OffensivePolicy.Critical config) implements EffectHandlers.Handler{
        @Override public double offensiveMultiplier(ServerPlayer p,LivingIncomingDamageEvent e,String id,int rank){return OffensiveNative.critical(p,id,rank,config);}
    }
    public static final class LowHealth extends Ranked<OffensivePolicy.LowHealth>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_SOURCE_AWARE;}
        public OffensivePolicy.LowHealth decode(Definition.Effect e){return OffensivePolicy.LowHealth.decode(e);}
        public EffectHandlers.Handler bind(OffensivePolicy.LowHealth c){return new LowHealthBound(c);}
    }
    private record LowHealthBound(OffensivePolicy.LowHealth config) implements EffectHandlers.Handler{
        @Override public double offensiveMultiplier(ServerPlayer p,LivingIncomingDamageEvent e,String id,int rank){return OffensiveNative.lowHealth(p,rank,config);}
    }
    public static final class Backstab extends Ranked<OffensivePolicy.Backstab>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_MELEE;}
        public OffensivePolicy.Backstab decode(Definition.Effect e){return OffensivePolicy.Backstab.decode(e);}
        public EffectHandlers.Handler bind(OffensivePolicy.Backstab c){return new BackstabBound(c);}
    }
    private record BackstabBound(OffensivePolicy.Backstab config) implements EffectHandlers.Handler{
        @Override public double offensiveMultiplier(ServerPlayer p,LivingIncomingDamageEvent e,String id,int rank){return OffensiveNative.backstab(p,e,rank,config);}
    }
    public static final class HitStreak extends Ranked<OffensivePolicy.HitStreak>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_SOURCE_AWARE;}
        public OffensivePolicy.HitStreak decode(Definition.Effect e){return OffensivePolicy.HitStreak.decode(e);}
        public EffectHandlers.Handler bind(OffensivePolicy.HitStreak c){return new HitStreakBound(c);}
    }
    private record HitStreakBound(OffensivePolicy.HitStreak config) implements EffectHandlers.Handler{
        @Override public double offensiveMultiplier(ServerPlayer p,LivingIncomingDamageEvent e,String id,int rank){return OffensiveNative.streak(p,e,id,rank,config);}
        @Override public void postHit(ServerPlayer p,LivingDamageEvent.Post e,String id,int rank){OffensiveNative.credit(p,e,id,config);}
    }
}
