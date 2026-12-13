package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.foundation.BlindnessOrdealPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Owns native ordeal lifecycle, including cleanup when the configured skill is lost. */
public final class OrdealRuntime {
    private OrdealRuntime(){}
    private static boolean active(ServerPlayer p){return ModeRuntime.value(p,"ordeal").equals("active");}
    private static void mode(ServerPlayer p,String value){ProgressionApi.setMode(p,BlindnessOrdealState.MODE,value);}
    public static void removeBlindness(ServerPlayer p){p.removeEffect(MobEffects.BLINDNESS);}
    static void tick(ServerPlayer p){
        if(!active(p))return;
        boolean[] found={false};
        EffectHandlers.dispatch(p,EffectHandlers.ORDEAL,(h,e,r)->{found[0]=true;h.tick(p,e,r);});
        if(!found[0])mode(p,"off"); // External blindness expires naturally as before.
    }
    static void kill(ServerPlayer p,LivingDeathEvent event){
        if(!active(p)||!p.hasEffect(MobEffects.BLINDNESS)||!(event.getEntity() instanceof Monster)
            ||event.getSource().getDirectEntity()!=p||!event.getSource().is(DamageTypes.PLAYER_ATTACK)
            ||!p.getMainHandItem().isEmpty())return;
        EffectHandlers.dispatch(p,EffectHandlers.ORDEAL,(h,e,r)->h.kill(p,event,e,r));
    }
    private static boolean complete(ServerPlayer p,BlindnessOrdealPolicy policy){
        return policy.hasCompletion()&&ProgressionApi.track(p,policy.path()).completed(policy.milestone());
    }
    public static void activeTick(ServerPlayer p,BlindnessOrdealPolicy policy){
        if(complete(p,policy)){mode(p,"done");removeBlindness(p);return;}
        if(policy.due(p.tickCount))p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,45,0,true,false));
    }
    public static void activeKill(ServerPlayer p,LivingDeathEvent event,BlindnessOrdealPolicy policy){
        if(!policy.hasKillEvent())return;
        ProgressionApi.recordExternal(p,policy.killEvent());
        if(complete(p,policy)){mode(p,"done");removeBlindness(p);}
    }
    static void forget(ServerPlayer p){if(active(p)){mode(p,"off");removeBlindness(p);}}
}
