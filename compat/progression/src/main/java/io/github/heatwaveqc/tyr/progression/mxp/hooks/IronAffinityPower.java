package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog;
import io.github.heatwaveqc.tyr.progression.runtime.MagicAffinityRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import java.util.List;

/** Exact Iron 3.16.3 AbstractSpell and SchoolType identifiers.
 * An addon spell can supply its actual registered ID and native school.
 * No payer or namespace inference; missing identity fails closed. */
public final class IronAffinityPower {
    private IronAffinityPower(){}
    public static float apply(Object spell,Entity actor,float nativeValue){
        if(!(actor instanceof ServerPlayer p)||!Float.isFinite(nativeValue)||nativeValue<=0)return nativeValue;
        Object school=MxpReflect.call(MxpReflect.call(spell,"getSchoolType"),"getId");
        Object spellId=MxpReflect.call(spell,"getSpellResource");
        if(!(school instanceof ResourceLocation sid)||!(spellId instanceof ResourceLocation id))return nativeValue;
        double value=MagicAffinityRuntime.potency(p,"irons_spellbooks",List.of(
            new MagicAffinityCatalog.Action("school",sid.toString()),
            new MagicAffinityCatalog.Action("spell",id.toString())),nativeValue);
        return (float)Math.min(Float.MAX_VALUE,value);
    }
}
