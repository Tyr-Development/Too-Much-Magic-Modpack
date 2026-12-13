package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.foundation.NeoSigilPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.NeoSigilPolicy.Context;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/** Observe originating native types, not the Anima payer, holder, or fluid network. */
public final class NeoDirectActions {
    private NeoDirectActions(){}
    private static final NativeCompletionScope EFFECT=new NativeCompletionScope();
    private static final ResourceKey<Registry<Object>> SIGILS=ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("neovitae","sigil_type"));
    private static boolean eligible(Player player,Level level){
        return player instanceof ServerPlayer p&&level==p.level()&&MxpPlayerPolicy.eligible(p)
            &&ModList.get().getModContainerById("neovitae").map(m->m.getModInfo().getVersion().toString().equals("1.1.54")).orElse(false);
    }
    private static void emit(Player actor,String kind,String id,Evidence evidence){
        if(actor instanceof ServerPlayer p&&id!=null)
            MagicAffinityReceipts.observe(p,new MagicActionIdentity("neovitae",List.of(new Action(kind,id)),evidence));
    }
    private static String sigil(Object item,ItemStack stack,Level level,Player p,Object actualEffect){
        try{
            if(!eligible(p,level)||stack==null||stack.isEmpty()||stack.getItem()!=item)return null;
            Object binding=MxpReflect.call(item,"getBinding",stack);
            if(binding==null||!Boolean.FALSE.equals(MxpReflect.call(binding,"isEmpty")))return null;
            Object type=MxpReflect.call(item,"getSigilType",stack,level);
            if(type==null)return null;
            if(actualEffect!=null){
                Object raw=MxpReflect.call(type,"effect");
                if(!(raw instanceof Optional<?> opt)||opt.orElse(null)!=actualEffect)return null;
            }
            var registry=level.registryAccess().registry(SIGILS).orElse(null);
            if(registry==null)return null;
            ResourceLocation id=registry.getKey(type);
            return id!=null&&id.getNamespace().equals("neovitae")?id.toString():null;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static boolean effect(Object effect,Level level,Player player,ItemStack stack,Context context,BooleanSupplier original){
        String id=stack==null?null:sigil(stack.getItem(),stack,level,player,effect);
        boolean scoped=NeoSigilPolicy.scoped(id,context);
        return EFFECT.around(player,()->{
            boolean result=original.getAsBoolean();
            if(NeoSigilPolicy.directReturn(id,context,result)&&eligible(player,level))
                emit(player,"ability",id,Evidence.NATIVE_EFFECT_RETURN);
            return result;
        },()->{if(scoped&&player!=null&&NeoSigilPolicy.completionWorld(id,player.level()==level)&&eligible(player,player.level()))emit(player,"ability",id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    public static void accepted(Player player,Level level,boolean accepted){
        if(accepted&&player!=null&&player.level()==level)EFFECT.accept(player,true);
    }
    public static void equipment(Player player,Level level,ItemStack actual,String id,Evidence evidence){
        try{
            if(eligible(player,level)&&actual!=null&&!actual.isEmpty()
                &&net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(actual.getItem()).toString().equals(id))
                emit(player,"ability",id,evidence);
        }catch(RuntimeException|LinkageError unavailable){/* observation fails closed */}
    }
    public record Toggle(String id,Boolean before){}
    public static Toggle beforeToggle(Object item,ItemStack stack,Level level,Player actor){
        String id=sigil(item,stack,level,actor,null);
        if(id==null)return null;
        Object before=MxpReflect.call(item,"getActivated",stack);
        return before instanceof Boolean b&&NeoSigilPolicy.toggle(id,b,true)?new Toggle(id,b):null;
    }
    public static void afterToggle(Object item,ItemStack stack,Level level,Player actor,Toggle start){
        if(start==null)return;
        try{
            Object after=MxpReflect.call(item,"getActivated",stack);
            if(after instanceof Boolean b&&eligible(actor,level)&&start.id().equals(sigil(item,stack,level,actor,null))
                &&NeoSigilPolicy.toggle(start.id(),start.before(),b))
                emit(actor,"ability",start.id(),Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* fail closed */}
    }
    public static String ritualId(Object ritual,Player player,Level level){
        try{
            if(!eligible(player,level))return null;
            Object raw=MxpReflect.staticCall("com.breakinblocks.neovitae.ritual.RitualRegistry","getId",ritual);
            return raw instanceof ResourceLocation id&&id.getNamespace().equals("neovitae")?id.toString():null;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static void master(Object tile,Player player,Level level,String id,boolean result){
        if(!result||id==null)return;
        try{
            if(!eligible(player,level)||!(tile instanceof BlockEntity be)||be.getLevel()!=level||level.getBlockEntity(be.getBlockPos())!=be)return;
            Object current=MxpReflect.call(tile,"getCurrentRitualId");
            if(current instanceof ResourceLocation key&&id.equals(key.toString())
                &&Boolean.TRUE.equals(MxpReflect.call(tile,"isActive"))&&player.getUUID().equals(MxpReflect.call(tile,"getOwner")))
                emit(player,"ritual",id,Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* fail closed */}
    }
    public static void imperfect(Player player,Level level,Object ritual,Object result){
        try{
            if(Boolean.TRUE.equals(MxpReflect.call(result,"successful"))){
                String id=ritualId(ritual,player,level);
                if(id!=null)emit(player,"ritual",id,Evidence.NATIVE_EFFECT_ACCEPTED);
            }
        }catch(RuntimeException|LinkageError unavailable){/* fail closed */}
    }
}
