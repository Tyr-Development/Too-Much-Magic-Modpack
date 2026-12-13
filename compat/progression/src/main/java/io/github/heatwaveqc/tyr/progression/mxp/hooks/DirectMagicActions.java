package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.foundation.DirectMagicPolicy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import java.util.List;

/** No provider class linkage, native mutations, or dependency on MXP awards. */
public final class DirectMagicActions {
    private DirectMagicActions(){}
    private static boolean pinned(String provider,String version){
        return ModList.get().getModContainerById(provider)
            .map(m->m.getModInfo().getVersion().toString().equals(version)).orElse(false);
    }
    private static String id(Object nativeAction,String accessor,String provider){
        Object raw=MxpReflect.call(nativeAction,accessor);
        return raw instanceof ResourceLocation key&&key.getNamespace().equals(provider)?key.toString():null;
    }
    private static void emit(ServerPlayer p,String provider,String kind,String id,Evidence evidence){
        if(id!=null)MagicAffinityReceipts.observe(p,new MagicActionIdentity(provider,List.of(new Action(kind,id)),evidence));
    }
    /** Return null on uncertain sustained state, true for ordinary casts or inactive sustained effects. */
    public static Boolean unicornActivating(Object ability,Object context){
        try{
            if(!pinned("unicornacademy","1.0.0"))return null;
            for(Class<?> c=ability.getClass();c!=null;c=c.getSuperclass()){
                if(!c.getName().equals("com.unicornacademy.magic.abilities.SustainedAbility"))continue;
                Object effect=MxpReflect.field(ability,"effect"),mount=MxpReflect.call(context,"unicorn");
                Object active=effect==null?null:MxpReflect.call(mount,"isEffectActive",effect);
                return active instanceof Boolean b?!b:null;
            }
            return true;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static void unicorn(Object ability,Object context,boolean accepted,Boolean activating){
        if(!accepted||!Boolean.TRUE.equals(activating))return;
        try{
            if(!pinned("unicornacademy","1.0.0"))return;
            Object rider=MxpReflect.call(context,"rider"),mount=MxpReflect.call(context,"unicorn");
            if(!(rider instanceof ServerPlayer p)||!(mount instanceof Entity e))return;
            if(!DirectMagicPolicy.unicornEffect(accepted,e.getControllingPassenger()==p&&e.level()==p.level(),true)
                ||MxpReflect.call(context,"ability")!=ability)return;
            emit(p,"unicornacademy","ability",id(ability,"id","unicornacademy"),Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    public static void jawrActivation(Player player,Object ability,boolean result){
        if(!result||!(player instanceof ServerPlayer p))return;
        try{
            if(!pinned("witchery","0.5.39+mc1.21.1"))return;
            String key=id(ability,"getId","witchery");
            if(DirectMagicPolicy.jawrActivation(key,result))
                emit(p,"witchery","ability",key,Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    /** Exact native action seam already establishes ownership and completion. */
    public static void jawrEffect(Player player,String action,Evidence evidence){
        if(!(player instanceof ServerPlayer p))return;
        try{
            if(!pinned("witchery","0.5.39+mc1.21.1"))return;
            emit(p,"witchery","ability","witchery:"+action,evidence);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    public static boolean forbiddenPinned(){
        try{return pinned("witchery","0.5.39+mc1.21.1")&&pinned("witchery_forbidden_magic","0.5.37+mc1.21.1");}
        catch(RuntimeException|LinkageError unavailable){return false;}
    }
    public static void forbiddenEffect(Player player,String action,Evidence evidence){
        if(!(player instanceof ServerPlayer p)||!forbiddenPinned())return;
        try{emit(p,"witchery_forbidden_magic","ability","witchery_forbidden_magic:"+action,evidence);}
        catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    public static boolean soulActive(Player p){
        if(!forbiddenPinned())return false;
        try{
            Object data=MxpReflect.staticCall("dev.sterner.witchery_forbidden_magic.feature.possession.SoulFormPlayerAttachment","getData",p);
            return Boolean.TRUE.equals(MxpReflect.call(data,"isSoulFormActive"));
        }catch(RuntimeException|LinkageError unavailable){return false;}
    }
    public static void transfix(Player player,Object target,int duration){
        if(!(target instanceof Entity e)||e.level()!=player.level()||duration<=0)return;
        try{
            if(Boolean.TRUE.equals(MxpReflect.call(target,"witchery$isTransfixed")))
                jawrEffect(player,"transfix",Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    public static void symbology(ServerPlayer player,Object spell){
        try{
            if(!pinned("witchery","0.5.39+mc1.21.1"))return;
            String key=id(spell,"getId","witchery");
            if(key!=null)emit(player,"witchery","spell",key,Evidence.NATIVE_EFFECT_RETURN);
            else if(forbiddenPinned())
                emit(player,"witchery_forbidden_magic","spell",id(spell,"getId","witchery_forbidden_magic"),Evidence.NATIVE_EFFECT_RETURN);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
}
