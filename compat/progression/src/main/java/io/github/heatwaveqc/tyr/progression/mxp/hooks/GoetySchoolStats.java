package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.foundation.GoetySchoolMath;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import java.util.Set;

/** Preserve native first-school selection, including multi-school order and gear.
 * Only propagate the Tyr-owned general additive portion to the selected school. */
public final class GoetySchoolStats {
    private GoetySchoolStats(){}
    private static final Set<String> SCHOOLS=Set.of("abyss","frost","geomancy","necromancy","nether","storm","void","wild","wind");
    public static double selected(LivingEntity actor,Holder<Attribute> selected,double nativeValue,boolean discount){
        if(!(actor instanceof Player)||!ModList.get().getModContainerById("goety")
            .filter(c->"3.2.3".equals(c.getModInfo().getVersion().toString())).isPresent())return nativeValue;
        var key=selected.unwrapKey().orElse(null);
        if(key==null||!key.location().getNamespace().equals("goety"))return nativeValue;
        String path=key.location().getPath(),suffix=discount?"_discount":"_potency";
        if(!path.endsWith(suffix)||!SCHOOLS.contains(path.substring(0,path.length()-suffix.length())))return nativeValue;
        var general=BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath("goety",discount?"soul_discount":"spell_potency")).orElse(null);
        if(general==null)return nativeValue;
        return GoetySchoolMath.selected(nativeValue,tyr(actor.getAttribute(general)),tyr(actor.getAttribute(selected)),discount);
    }
    private static double tyr(AttributeInstance attribute){
        if(attribute==null)return 0;
        double amount=0;
        for(AttributeModifier modifier:attribute.getModifiers()){
            if(modifier.id().getNamespace().equals("tyr_progression")&&modifier.operation()==AttributeModifier.Operation.ADD_VALUE)
                amount+=modifier.amount();
        }
        return Double.isFinite(amount)?amount:0;
    }
}
