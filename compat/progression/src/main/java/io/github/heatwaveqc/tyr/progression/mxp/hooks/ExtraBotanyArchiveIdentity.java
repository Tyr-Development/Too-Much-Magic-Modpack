package io.github.heatwaveqc.tyr.progression.mxp.hooks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Resolve the actual selected native variant, not an independent copied item. */
public final class ExtraBotanyArchiveIdentity {
    private ExtraBotanyArchiveIdentity(){}
    public static boolean selected(Player p,Level level,ItemStack stack,String variant){
        if(!"extrabotany:void_archives".equals(BotaniaDirectActions.id(p,level,stack)))return false;
        try{
            Object resolved=MxpReflect.staticCall("velrondevs.extrabotany.common.item.relic.void_archives.VoidArchivesItem","getVariant",stack);
            return variant.equals(MxpReflect.call(resolved,"getId"));
        }catch(RuntimeException|LinkageError unavailable){return false;}
    }
}
