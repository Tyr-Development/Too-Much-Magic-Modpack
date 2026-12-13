package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.AreaPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.AreaScheduler;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import java.util.function.IntUnaryOperator;

/** Bind once per configuration. Native execution is deferred until the scheduler grants a budget. */
public final class AreaCapabilities {
    private AreaCapabilities(){}
    private static AreaScheduler.Operation operation(String id,AreaPolicy.Schedule s,IntUnaryOperator execute){
        return new AreaScheduler.Operation(id,s.interval(),s.maxTargets(),execute);
    }
    public abstract static class Ranked<C> implements EffectHandlers.Capability<C>{
        @Override public final boolean supportsRankValues(){return true;}
    }
    public static final class Magnet extends Ranked<AreaPolicy.Magnet>{
        public AreaPolicy.Magnet decode(Definition.Effect e){return AreaPolicy.Magnet.decode(e);}
        public EffectHandlers.Handler bind(AreaPolicy.Magnet c){return new MagnetBound(c);}
    }
    private record MagnetBound(AreaPolicy.Magnet config) implements EffectHandlers.Handler{
        @Override public AreaScheduler.Operation areaOperation(ServerPlayer p,String id,int rank){
            return operation(id,config.schedule(),limit->AreaNative.magnet(p,rank,config,limit));
        }
    }
    public static final class Pulse implements EffectHandlers.Capability<AreaPolicy.Pulse>{
        public AreaPolicy.Pulse decode(Definition.Effect e){return AreaPolicy.Pulse.decode(e);}
        public EffectHandlers.Handler bind(AreaPolicy.Pulse c){return new PulseBound(c);}
    }
    private record PulseBound(AreaPolicy.Pulse config) implements EffectHandlers.Handler{
        @Override public AreaScheduler.Operation areaOperation(ServerPlayer p,String id,int rank){
            return operation(id,config.schedule(),limit->AreaNative.pulse(p,rank,config,limit));
        }
    }
    public static final class Mark extends Ranked<AreaPolicy.Mark>{
        public AreaPolicy.Mark decode(Definition.Effect e){return AreaPolicy.Mark.decode(e);}
        public EffectHandlers.Handler bind(AreaPolicy.Mark c){return new MarkBound(c);}
    }
    private record MarkBound(AreaPolicy.Mark config) implements EffectHandlers.Handler{
        @Override public AreaScheduler.Operation areaOperation(ServerPlayer p,String id,int rank){
            return operation(id,config.schedule(),limit->AreaNative.mark(p,rank,config,limit));
        }
    }
    public static final class Pull extends Ranked<AreaPolicy.Motion>{
        public AreaPolicy.Motion decode(Definition.Effect e){return AreaPolicy.Motion.decode(e);}
        public EffectHandlers.Handler bind(AreaPolicy.Motion c){return new PullBound(c);}
    }
    private record PullBound(AreaPolicy.Motion config) implements EffectHandlers.Handler{
        @Override public AreaScheduler.Operation areaOperation(ServerPlayer p,String id,int rank){
            return operation(id,config.schedule(),limit->AreaNative.motion(p,id,rank,config,limit,true));
        }
    }
    public static final class Landing extends Ranked<AreaPolicy.Motion>{
        public AreaPolicy.Motion decode(Definition.Effect e){return AreaPolicy.Motion.decode(e);}
        public EffectHandlers.Handler bind(AreaPolicy.Motion c){return new LandingBound(c);}
    }
    private record LandingBound(AreaPolicy.Motion config) implements EffectHandlers.Handler{
        @Override public AreaScheduler.Operation landingOperation(ServerPlayer p,LivingFallEvent event,String id,int rank){
            if(!config.landingEligible(event.getDistance()))return null;
            return operation(id,config.schedule(),limit->AreaNative.motion(p,id,rank,config,limit,false));
        }
    }
}
