package io.github.heatwaveqc.tyr.progression.mxp.hooks;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.function.BooleanSupplier;

/** Exact player-owned native skill dispatcher, not autonomous projectile updates. */
public final class ExtraBotanyRelicSkillScope {
    private ExtraBotanyRelicSkillScope(){}
    private static final NativeCompletionScope SCOPE=new NativeCompletionScope();
    public static boolean use(Player p,ItemStack stack,BooleanSupplier run){
        Level level=p.level();String id=BotaniaDirectActions.id(p,level,stack);
        return SCOPE.around(p,run::getAsBoolean,()->{
            if(id!=null&&id.startsWith("extrabotany:"))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        });
    }
    public static void spawn(LivingEntity actor,Level level,Entity projectile,boolean result){
        SCOPE.accept(actor,result&&actor!=null&&actor.level()==level&&projectile.level()==level);
    }
}
