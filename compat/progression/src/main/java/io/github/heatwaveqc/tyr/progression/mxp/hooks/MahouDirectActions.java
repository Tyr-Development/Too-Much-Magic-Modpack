package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.foundation.MahouDirectPolicy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import java.util.List;

/** Observe only exact completed native seams. No provider class linkage or mana mutation. */
public final class MahouDirectActions {
    private MahouDirectActions(){}
    private static boolean pinned(){
        return ModList.get().getModContainerById("mahoutsukai")
            .map(m->m.getModInfo().getVersion().toString().equals("1.21.1-v1.36.31")).orElse(false);
    }
    public static boolean eligible(Player player){
        return player instanceof ServerPlayer p&&MxpPlayerPolicy.eligible(p)&&pinned();
    }
    private static void emit(ServerPlayer p,String id,Evidence evidence){
        MagicAffinityReceipts.observe(p,new MagicActionIdentity("mahoutsukai",List.of(new Action("spell",id)),evidence));
    }
    /** Snapshot identity before the scroll implementation can change the stack. */
    public static String scrollId(Object nativeScroll,Player player,ItemStack stack){
        try{
            if(!eligible(player)||!(nativeScroll instanceof Item item)||stack==null||stack.isEmpty()||stack.getItem()!=item)return null;
            String id=BuiltInRegistries.ITEM.getKey(item).toString();
            return MahouDirectPolicy.scroll(id,true)?id:null;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static void scrollCompleted(Player player,String id,boolean nativeResult){
        if(!(player instanceof ServerPlayer p)||!MahouDirectPolicy.scroll(id,nativeResult))return;
        try{if(eligible(p))emit(p,id,Evidence.NATIVE_EFFECT_RETURN);}
        catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    /** Dedicated native seams, after the specific effect has completed. */
    public static void completed(Player player,String id,Evidence evidence){
        try{if(eligible(player)&&id.startsWith("mahoutsukai:"))emit((ServerPlayer)player,id,evidence);}
        catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    public static boolean liveOwned(net.minecraft.world.entity.Entity entity,Player player){
        try{
            return eligible(player)&&entity.isAlive()&&entity.level()==player.level()
                &&entity.level() instanceof net.minecraft.server.level.ServerLevel level
                &&level.getEntity(entity.getId())==entity
                &&player.getUUID().equals(MxpReflect.call(entity,"getCasterUUID"));
        }catch(RuntimeException|LinkageError unavailable){return false;}
    }
    /** Match the actual held scroll, or the currently selected scroll in the held Mystic Code. */
    public static boolean fallenDownHeld(Player player,ItemStack held){
        try{
            if(!eligible(player)||held==null||held.isEmpty()||!player.isUsingItem()||player.getUseItem()!=held)return false;
            String id=BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
            if(id.equals("mahoutsukai:scroll_fallen_down"))return true;
            if(!id.equals("mahoutsukai:mystic_code")&&!id.equals("mahoutsukai:mystic_code_first_sorcery"))return false;
            Object slot=MxpReflect.staticCall("stepsword.mahoutsukai.item.mysticcode.MysticCode","getSlot",held);
            if(!(slot instanceof Integer i)||i<0||i>=3)return false;
            Object inventory=MxpReflect.staticCall("stepsword.mahoutsukai.util.Utils","getMCInventory",held);
            Object selected=MxpReflect.call(inventory,"getStackInSlot",i);
            return selected instanceof ItemStack scroll&&!scroll.isEmpty()&&
                BuiltInRegistries.ITEM.getKey(scroll.getItem()).toString().equals("mahoutsukai:scroll_fallen_down");
        }catch(RuntimeException|LinkageError unavailable){return false;}
    }
    public record BoundaryStart(BlockEntity tile,String id,Boolean on){}
    private static Boolean switchOn(Object tile){
        Object raw=MxpReflect.call(tile,"getSwitchOn");
        return raw instanceof Boolean on?on:null;
    }
    private static boolean live(BlockEntity tile,Player player){
        var level=tile.getLevel();
        return level!=null&&level==player.level()&&level.hasChunkAt(tile.getBlockPos())
            &&level.getBlockEntity(tile.getBlockPos())==tile;
    }
    public static BoundaryStart boundaryStart(Object nativeTile,Player player){
        try{
            if(!eligible(player)||!(nativeTile instanceof BlockEntity tile)||!live(tile,player))return null;
            String id=BuiltInRegistries.BLOCK.getKey(tile.getBlockState().getBlock()).toString();
            Boolean on=switchOn(nativeTile);
            return MahouDirectPolicy.boundary(id,on,true)?new BoundaryStart(tile,id,on):null;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static void boundaryCompleted(Player player,BoundaryStart start){
        if(start==null||!(player instanceof ServerPlayer p))return;
        try{
            if(!eligible(p)||!live(start.tile(),p))return;
            String actual=BuiltInRegistries.BLOCK.getKey(start.tile().getBlockState().getBlock()).toString();
            if(start.id().equals(actual)&&MahouDirectPolicy.boundary(actual,start.on(),switchOn(start.tile())))
                emit(p,actual,Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
}
