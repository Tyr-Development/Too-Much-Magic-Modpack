package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.WaterWalkingPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;

public final class WaterWalkingCapability implements EffectHandlers.Capability<WaterWalkingCapability.Configuration> {
    public enum Configuration { INSTANCE }
    @Override public Configuration decode(Definition.Effect effect){return Configuration.INSTANCE;}
    @Override public EffectHandlers.Handler bind(Configuration configuration){return new Bound();}
    private static final class Bound implements EffectHandlers.Handler {
        @Override public void tick(ServerPlayer p,Definition.Effect effect,int rank){
            if(!WaterWalkingPolicy.allowed(p.isCrouching(),p.isPassenger(),p.isUnderWater(),p.isFallFlying()))return;
            if(p.serverLevel().getFluidState(p.blockPosition().below()).is(FluidTags.WATER)){
                var speed=p.getDeltaMovement();
                if(WaterWalkingPolicy.lift(speed.y))p.setDeltaMovement(speed.x,WaterWalkingPolicy.MIN_VERTICAL,speed.z);
                p.fallDistance=0;
            }
        }
    }
}
