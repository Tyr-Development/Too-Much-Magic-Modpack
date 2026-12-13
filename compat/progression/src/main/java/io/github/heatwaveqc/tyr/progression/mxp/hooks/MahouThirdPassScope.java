package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.function.Supplier;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicBoolean;

/** Deliberate invocation scopes, including delayed grail callbacks. Never mutate native results. */
public final class MahouThirdPassScope {
    private MahouThirdPassScope(){}
    private static final NativeCompletionScope DELIVERY=new NativeCompletionScope(), GRAIL=new NativeCompletionScope();
    public static <T> T delivery(Player p,String id,Supplier<T> original){
        return DELIVERY.around(p,original,()->MahouDirectActions.completed(p,id,Evidence.NATIVE_EFFECT_ACCEPTED));
    }
    public static void delivered(Player p,boolean accepted){DELIVERY.accept(p,accepted);}
    public static <T> Consumer<T> grail(Player p,Level level,Consumer<T> original){
        AtomicBoolean observed=new AtomicBoolean();
        return data->{
            if(!MahouDirectActions.eligible(p)||p.level()!=level||observed.get()){
                original.accept(data);return;
            }
            GRAIL.around(p,()->{original.accept(data);return null;},()->{
                if(p.level()==level&&observed.compareAndSet(false,true))
                    MahouDirectActions.completed(p,"mahoutsukai:scroll_cup_of_heaven",Evidence.NATIVE_EFFECT_ACCEPTED);
            });
        };
    }
    public static void grailApplied(Player p,boolean accepted){GRAIL.accept(p,accepted);}
}
