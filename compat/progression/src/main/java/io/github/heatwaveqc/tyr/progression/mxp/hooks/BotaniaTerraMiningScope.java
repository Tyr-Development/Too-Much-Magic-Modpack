package io.github.heatwaveqc.tyr.progression.mxp.hooks;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Scope only the Shatterer's extra block operation, not the ordinary initial mining action. */
public final class BotaniaTerraMiningScope {
    private BotaniaTerraMiningScope(){}
    private static final NativeCompletionScope SCOPE=new NativeCompletionScope();
    public static void around(Player p,ItemStack stack,Runnable run){
        Level level=p.level();String id=BotaniaDirectActions.id(p,level,stack);
        SCOPE.around(p,()->{run.run();return null;},()->{
            if("botania:terra_pick".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        });
    }
    public static void accepted(Player p,boolean result){SCOPE.accept(p,result);}
}
