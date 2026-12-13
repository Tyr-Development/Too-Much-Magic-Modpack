package io.github.heatwaveqc.tyr.progression.mxp.hooks;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import java.util.function.Supplier;

/** Bridge the specific ability invocation to its shared necromancy handler's accepted spawn. */
public final class ForbiddenSummonScope {
    private static final NativeCompletionScope SCOPE=new NativeCompletionScope();
    private ForbiddenSummonScope(){}
    public static boolean cast(Player p,Supplier<Boolean> original){
        return SCOPE.around(p,original,()->DirectMagicActions.forbiddenEffect(p,"summon_undead",Evidence.NATIVE_EFFECT_ACCEPTED));
    }
    public static void spawned(Player p,boolean accepted){SCOPE.accept(p,accepted);}
}
