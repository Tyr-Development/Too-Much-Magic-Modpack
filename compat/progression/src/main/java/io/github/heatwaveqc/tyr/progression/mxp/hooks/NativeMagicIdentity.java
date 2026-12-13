package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Read only the actual native spell/effect objects passed by existing adapters.
 * Reflection failure leaves classification unknown; never change native operation. */
public final class NativeMagicIdentity {
    private NativeMagicIdentity(){}
    private static void add(List<Action> out,String kind,Object raw){
        String id=raw instanceof String s?s:raw instanceof ResourceLocation rl?rl.toString():null;
        if(id!=null&&id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))out.add(new Action(kind,id));
    }
    private static void school(List<Action> out,String namespace,Object raw){
        if(raw instanceof String name&&name.matches("[a-z0-9_]+"))add(out,"school",namespace+":"+name);
    }
    private static MagicActionIdentity identity(String provider,Evidence evidence,List<Action> actions){
        return new MagicActionIdentity(provider,actions,evidence);
    }
    public static MagicActionIdentity iron(Object eventOrSpell,Evidence evidence){
        try{
            var actions=new ArrayList<Action>();
            add(actions,"spell",MxpReflect.call(eventOrSpell,"getSpellId"));
            add(actions,"school",MxpReflect.call(MxpReflect.call(eventOrSpell,"getSchoolType"),"getId"));
            return identity("irons_spellbooks",evidence,actions);
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    private static boolean effect(Object part){
        for(Class<?> type=part==null?null:part.getClass();type!=null;type=type.getSuperclass())
            if(type.getName().equals("com.hollingsworth.arsnouveau.api.spell.AbstractEffect"))return true;
        return false;
    }
    public static MagicActionIdentity ars(Object context){
        try{
            var actions=new ArrayList<Action>();
            Object raw=MxpReflect.call(MxpReflect.call(context,"getSpell"),"recipe");
            if(!(raw instanceof Iterable<?> parts))return null;
            for(Object part:parts){
                if(!effect(part))continue; // no delivery forms or augments becoming affinities
                add(actions,"glyph",MxpReflect.call(part,"getRegistryName"));
                Object schools=MxpReflect.field(part,"spellSchools");
                if(schools instanceof Iterable<?> list)for(Object s:list)school(actions,"ars_nouveau",MxpReflect.call(s,"getId"));
            }
            // Composition snapshot, NOT proof every glyph hit or resolved.
            return identity("ars_nouveau",Evidence.PAID_CAST,actions);
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static MagicActionIdentity goety(Object spell,ItemStack wand){
        try{
            var actions=new ArrayList<Action>();
            Object raw=MxpReflect.call(spell,"getSpellTypes");
            if(raw instanceof Iterable<?> types)for(Object type:types)school(actions,"goety",MxpReflect.call(type,"getBaseName"));
            Object focus=MxpReflect.staticCall("com.Polarice3.Goety.api.items.magic.IWand","getFocus",wand);
            // An event may replace the actual cast spell. Do not label it by a different focus.
            if(focus instanceof ItemStack stack&&!stack.isEmpty()&&MxpReflect.call(wand.getItem(),"getSpell",wand)==spell)
                add(actions,"focus",BuiltInRegistries.ITEM.getKey(stack.getItem()));
            return identity("goety",Evidence.PAID_EFFECT_RETURN,actions);
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static MagicActionIdentity primal(Object spellPackage){
        return primal(spellPackage,Evidence.PAID_EFFECT_RETURN);
    }
    public static MagicActionIdentity primal(Object spellPackage,Evidence evidence){
        return primalSource(PrimalSourceProbe.source(spellPackage,false),evidence);
    }
    /** Direct observations require active native delivery and payload components. */
    public static MagicActionIdentity primalDirect(Object spellPackage){
        return primalSource(PrimalSourceProbe.source(spellPackage,true),Evidence.NATIVE_EFFECT_RETURN);
    }
    private static MagicActionIdentity primalSource(Object source,Evidence evidence){
        try{
            var actions=new ArrayList<Action>();
            add(actions,"payload_source",source);
            return actions.isEmpty()?null:identity("primalmagick",evidence,actions);
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    // Native ritual receipts are already allowlisted, actor-bound and terminal.
    // Exact Malum aspect crosswalk from pinned native rite registry, not ingredients.
    private static final Map<String,List<String>> MALUM=Map.of(
        "arcane",List.of("undirected_rite","unchained_rite"),
        "sacred",List.of("rite_of_healing","rite_of_nourishment","rite_of_nurturing","rite_of_lust"),
        "wicked",List.of("rite_of_harming","rite_of_empowerment","rite_of_culling","rite_of_rending"),
        "aerial",List.of("rite_of_the_howling_gale","rite_of_the_sky_tether","rite_of_gravity","rite_of_ascension"),
        "aqueous",List.of("rite_of_the_flowing_grasp","rite_of_the_good_tides","rite_of_soaking","rite_of_sapping"),
        "earthen",List.of("rite_of_the_stone_ward","rite_of_the_oaken_might","rite_of_creation","rite_of_destruction"),
        "infernal",List.of("rite_of_the_burning_fervor","rite_of_the_fiery_embrace","rite_of_smelting","rite_of_quickening"));
    public static MagicActionIdentity ritual(String recipe){
        if(recipe==null||!recipe.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))return null;
        String provider=recipe.substring(0,recipe.indexOf(':'));
        var actions=new ArrayList<Action>();
        add(actions,"ritual",recipe);
        if(recipe.startsWith("malum:totem/")){
            String nativePath=recipe.substring("malum:totem/".length());
            MALUM.forEach((aspect,paths)->{
                if(paths.contains(nativePath))add(actions,"spirit_aspect","malum:"+aspect);
            });
            add(actions,"ritual","malum:"+nativePath);
        }
        // Provider comes from the verified allowlisted receipt, never arbitrary recipe discovery.
        return identity(provider,Evidence.RITUAL_SETTLED,actions);
    }
}
