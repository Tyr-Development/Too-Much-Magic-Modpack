package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import java.util.List;

/** Native completion observations only; independent of portable mana/MXP bookkeeping. */
public final class BotaniaDirectActions {
    private BotaniaDirectActions(){}
    public static boolean eligible(Player actor,Level level){
        try{
            return actor instanceof ServerPlayer p&&p.level()==level&&MxpPlayerPolicy.eligible(p)
                &&ModList.get().getModContainerById("botania")
                .map(m->m.getModInfo().getVersion().toString().equals("2.0.2")).orElse(false);
        }catch(RuntimeException|LinkageError unavailable){return false;}
    }
    public static String id(Player actor,Level level,ItemStack stack){
        try{
            if(!eligible(actor,level)||stack==null||stack.isEmpty())return null;
            String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            return BotaniaDirectPolicy.accepted(id,true)&&providerPinned(id)?id:null;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    private static boolean providerPinned(String id){
        return !id.startsWith("extrabotany:")||ModList.get().getModContainerById("extrabotany")
            .map(m->m.getModInfo().getVersion().toString().equals("1.0.4")).orElse(false);
    }
    public static void completed(Player actor,Level level,String id,Evidence evidence){
        try{
            if(eligible(actor,level)&&BotaniaDirectPolicy.accepted(id,true)&&providerPinned(id))
                MagicAffinityReceipts.observe((ServerPlayer)actor,new MagicActionIdentity(id.substring(0,id.indexOf(':')),
                    List.of(new Action("ability",id)),evidence));
        }catch(RuntimeException|LinkageError unavailable){/* fail closed */}
    }
}
