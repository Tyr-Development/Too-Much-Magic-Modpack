package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog;
import io.github.heatwaveqc.tyr.progression.runtime.MagicAffinityRuntime;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;

/** Pinned direct personal Ars glyph boundary, not whole-spell classification.
 * Never use payer, root owner, the whole recipe, a turret or a fake caster as identity. */
public final class ArsAffinityPower {
    private ArsAffinityPower(){}
    private static final Set<String> NATIVE_SCHOOLS=Set.of("air","earth","fire","water","elemental",
        "abjuration","conjuration","necromancy","manipulation");
    /** Independently verified addon boundary in the same Ars spell system.
     * Native glyph ID and school remain exact; no duplicate provider grant. */
    public static float applyElemental(Object glyph,LivingEntity caster,Object context,float base){
        if(!ModList.get().getModContainerById("ars_elemental")
            .filter(c->c.getModInfo().getVersion().toString().equals("0.7.11.3")).isPresent())return base;
        Object id=MxpReflect.call(glyph,"getRegistryName");
        if(!(id instanceof ResourceLocation key)||!key.getNamespace().equals("ars_elemental"))return base;
        return apply(glyph,caster,context,base);
    }
    public static float apply(Object glyph,LivingEntity caster,Object context,float base){
        if(!(caster instanceof ServerPlayer p)||!Float.isFinite(base)||base<=0||
            !ModList.get().getModContainerById("ars_nouveau")
                .filter(c->c.getModInfo().getVersion().toString().equals("5.13.5")).isPresent())return base;
        if(MxpReflect.call(context,"getUnwrappedCaster")!=p||
           MxpReflect.field(context,"castingTile")!=null||
           !"player".equals(MxpReflect.field(MxpReflect.call(context,"getType"),"id")))return base;
        Object glyphId=MxpReflect.call(glyph,"getRegistryName");
        if(!(glyphId instanceof ResourceLocation id))return base;
        var actions=new ArrayList<MagicAffinityCatalog.Action>();
        actions.add(new MagicAffinityCatalog.Action("glyph",id.toString()));
        // AbstractSpellPart constructor populates this public registered list from
        // getSchools(), which is protected for many vanilla and addon glyphs.
        Object schools=MxpReflect.field(glyph,"spellSchools");
        if(schools instanceof Iterable<?> list){
            for(Object school:list){
                Object schoolId=MxpReflect.call(school,"getId");
                if(schoolId instanceof String nativeId&&NATIVE_SCHOOLS.contains(nativeId))
                    actions.add(new MagicAffinityCatalog.Action("school","ars_nouveau:"+nativeId));
            }
        }
        double adjusted=MagicAffinityRuntime.potency(p,"ars_nouveau",actions,base);
        return (float)Math.min(Float.MAX_VALUE,adjusted);
    }
}
