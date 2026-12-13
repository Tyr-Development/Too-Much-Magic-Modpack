package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.BlinkPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.DetectionPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class ReactionCapabilities {
    private ReactionCapabilities(){}
    public enum Enabled{INSTANCE}
    public abstract static class Flag implements EffectHandlers.Capability<Enabled>{
        @Override public final Enabled decode(Definition.Effect e){return Enabled.INSTANCE;}
    }
    public static final class Blink implements EffectHandlers.Capability<BlinkPolicy>{
        public BlinkPolicy decode(Definition.Effect e){return BlinkPolicy.decode(e);}
        public EffectHandlers.Handler bind(BlinkPolicy p){return new BlinkBound(p);}
    }
    private record BlinkBound(BlinkPolicy policy) implements EffectHandlers.Handler{
        @Override public boolean invoke(ServerPlayer p,Definition.Effect e,int rank){return ReactionNative.blink(p,policy);}
    }
    public static final class CatchArrows extends Flag{
        public EffectHandlers.Handler bind(Enabled c){return new ArrowBound();}
    }
    private static final class ArrowBound implements EffectHandlers.Handler{
        @Override public void projectileImpact(ServerPlayer p,ProjectileImpactEvent e,Definition.Effect f,int rank){ReactionNative.arrowImpact(p,e);}
    }
    public static final class LavaProtection extends Flag{
        public EffectHandlers.Handler bind(Enabled c){return new LavaBound();}
    }
    private static final class LavaBound implements EffectHandlers.Handler{
        @Override public void incoming(ServerPlayer p,LivingIncomingDamageEvent e,Definition.Effect f,int rank){ReactionNative.lava(p,e);}
    }
    public static final class CreeperPeace extends Flag{
        public EffectHandlers.Handler bind(Enabled c){return new CreeperBound();}
    }
    private static final class CreeperBound implements EffectHandlers.Handler{
        @Override public void entityInteract(ServerPlayer p,PlayerInteractEvent.EntityInteract e,Definition.Effect f,int rank){ReactionNative.kiss(p,e);}
    }
    public static final class Detection implements EffectHandlers.Capability<DetectionPolicy>{
        public DetectionPolicy decode(Definition.Effect e){return DetectionPolicy.decode(e);}
        public boolean supportsRankValues(){return true;}
        public EffectHandlers.Handler bind(DetectionPolicy p){return new DetectionBound(p);}
    }
    private record DetectionBound(DetectionPolicy policy) implements EffectHandlers.Handler{
        @Override public void contributeDetection(ServerPlayer p,LivingChangeTargetEvent e,DetectionPolicy.Contributions c,int rank){ReactionNative.detection(p,e,policy,c,rank);}
    }
    public static final class Neutrality implements EffectHandlers.Capability<String>{
        public String decode(Definition.Effect e){return e.selector();}
        public EffectHandlers.Handler bind(String selector){return new NeutralityBound(selector);}
    }
    private record NeutralityBound(String selector) implements EffectHandlers.Handler{
        @Override public boolean neutralizes(ServerPlayer p,LivingChangeTargetEvent e){return ReactionNative.neutralizes(e,selector);}
    }
}
