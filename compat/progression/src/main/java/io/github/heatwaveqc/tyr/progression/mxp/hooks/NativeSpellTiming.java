package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.foundation.NativeTimingMath;
import io.github.heatwaveqc.tyr.progression.runtime.MagicSkillRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;
import java.util.function.Supplier;

/** Only exact native spell admission/timer sites may call these helpers. */
public final class NativeSpellTiming {
    private NativeSpellTiming(){}
    public static int cooldown(Entity player,String source,int ticks){
        return player instanceof ServerPlayer p?(int)MagicSkillRuntime.cooldown(p,source,ticks,NativeTimingMath.LIMIT):ticks;
    }
    public static int strictCastThreshold(Entity player,String source,int threshold){
        if(!(player instanceof ServerPlayer p))return threshold;
        return NativeTimingMath.strictThreshold(threshold,MagicSkillRuntime.contribution(
            p,"magic_cast_time_reduction",source,NativeTimingMath.LIMIT));
    }
    private static final ThreadLocal<ServerPlayer> SCRIPTOR=new ThreadLocal<>();
    public static <T> T scriptorScope(Object actor,Supplier<T> action){
        ServerPlayer previous=SCRIPTOR.get();
        if(actor instanceof ServerPlayer p)SCRIPTOR.set(p);else SCRIPTOR.remove();
        try{return action.get();}finally{if(previous==null)SCRIPTOR.remove();else SCRIPTOR.set(previous);}
    }
    public static long scriptorCost(Entity actor,long raw){
        if(!(actor instanceof ServerPlayer p)||SCRIPTOR.get()!=p||ModList.get().isLoaded("scriptor_mana"))return raw;
        long divisor=1;
        for(var effect:p.getActiveEffects()){
            var key=BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
            if(key!=null&&key.toString().equals("scriptor:silver_tongue")){
                divisor=(long)effect.getAmplifier()+2;
                break;
            }
        }
        return NativeTimingMath.scriptorCost(raw,divisor,MagicSkillRuntime.contribution(
            p,"magic_cooldown_reduction","scriptor:personal_spell",NativeTimingMath.LIMIT));
    }
}
