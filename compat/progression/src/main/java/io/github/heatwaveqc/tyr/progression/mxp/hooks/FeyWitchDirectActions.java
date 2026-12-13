package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import java.util.List;

/** Observations never settle or rebate magic resources. */
public final class FeyWitchDirectActions {
    private FeyWitchDirectActions(){}
    private static boolean eligible(Player player,Level level,String provider){
        try{
            // Hexerei release 0.5.0.3 actually reports internal mod version 0.5.
            String version=switch(provider){case "feywild"->"5.6.4";case "hexerei"->"0.5";default->null;};
            return version!=null&&player instanceof ServerPlayer p&&p.level()==level&&MxpPlayerPolicy.eligible(p)
                &&ModList.get().getModContainerById(provider).map(m->version.equals(m.getModInfo().getVersion().toString())).orElse(false);
        }catch(RuntimeException|LinkageError unavailable){return false;}
    }
    public static String id(Player actor,Level level,ItemStack stack,String provider){
        try{
            if(!eligible(actor,level,provider)||stack==null||stack.isEmpty())return null;
            var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
            return provider.equals(id.getNamespace())?id.toString():null;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static void completed(Player actor,Level level,String provider,String id){
        try{
            if(id!=null&&id.startsWith(provider+":")&&eligible(actor,level,provider))
                MagicAffinityReceipts.observe((ServerPlayer)actor,new MagicActionIdentity(provider,List.of(new Action("ability",id)),Evidence.NATIVE_EFFECT_ACCEPTED));
        }catch(RuntimeException|LinkageError unavailable){/* fail closed */}
    }
}
