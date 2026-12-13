package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.StatusPolicy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Shared finite status application: preserve stronger/longer effects, no instant effects. */
public final class StatusRuntime {
    private StatusRuntime(){}
    public static void apply(LivingEntity target,StatusPolicy policy){
        if(!target.isAlive())return;
        var holder=BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(policy.effect())).orElse(null);
        if(holder==null||holder.value().isInstantenous())return;
        var existing=target.getEffect(holder);
        if(existing!=null&&!policy.replace(existing.getAmplifier(),existing.getDuration()))return;
        target.addEffect(new MobEffectInstance(holder,policy.duration(),policy.amplifier(),true,false,true));
    }
}
