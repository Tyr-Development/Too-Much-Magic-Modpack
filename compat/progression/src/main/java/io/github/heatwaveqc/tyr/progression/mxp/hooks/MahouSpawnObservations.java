package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import java.util.function.Supplier;

/** One exact scroll invocation; no observations from unrelated helper callers. */
public final class MahouSpawnObservations {
    private MahouSpawnObservations(){}
    private static final NativeCompletionScope FAMILIAR=new NativeCompletionScope(), RHO=new NativeCompletionScope(), MENTAL=new NativeCompletionScope(), GEAS=new NativeCompletionScope();
    private static NativeCompletionScope scope(String id){
        return switch(id){
            case "summon_familiar" -> FAMILIAR;
            case "rho_aias" -> RHO;
            case "mental_displacement" -> MENTAL;
            case "geas" -> GEAS;
            default -> throw new IllegalArgumentException(id);
        };
    }
    public static <T> T around(Player player,String id,Supplier<T> action){
        return scope(id).around(player,action,()->MahouDirectActions.completed(player,"mahoutsukai:scroll_"+id,Evidence.NATIVE_EFFECT_ACCEPTED));
    }
    public static void spawn(Player player,String id,Level level,Entity entity,boolean accepted){
        scope(id).accept(player,accepted&&player!=null&&level==player.level()&&entity.level()==level);
    }
    public static void geas(Player player,boolean added){GEAS.accept(player,added);}
}
