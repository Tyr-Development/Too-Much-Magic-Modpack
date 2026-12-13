package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.PurificationPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.BlindnessOrdealState;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import java.util.ArrayList;

public final class PurificationCapability implements EffectHandlers.Capability<PurificationPolicy> {
    @Override public PurificationPolicy decode(Definition.Effect effect){return PurificationPolicy.decode(effect);}
    @Override public EffectHandlers.Handler bind(PurificationPolicy policy){return new Bound(policy);}
    private record Bound(PurificationPolicy policy) implements EffectHandlers.Handler {
        @Override public void tick(ServerPlayer player,Definition.Effect effect,int rank){
            if(!policy.due(player.tickCount))return;
            for(var instance:new ArrayList<>(player.getActiveEffects())){
                if(instance.getEffect().value().getCategory()!=MobEffectCategory.HARMFUL)continue;
                boolean protectedOrdeal=instance.getEffect().equals(MobEffects.BLINDNESS)
                    &&BlindnessOrdealState.protectsBlindness(player);
                String id=instance.getEffect().unwrapKey().map(k->k.location().toString()).orElse("");
                if(policy.removes(id,true,protectedOrdeal))player.removeEffect(instance.getEffect());
            }
        }
    }
}
