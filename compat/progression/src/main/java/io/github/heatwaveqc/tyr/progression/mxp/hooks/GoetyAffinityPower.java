package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog;
import io.github.heatwaveqc.tyr.progression.foundation.SpellExecutionMagnitude;
import io.github.heatwaveqc.tyr.progression.runtime.MagicAffinityRuntime;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/** Source candidate for Goety 3.2.3. Only the verified native result scope
 * supplies attribution. Native flat potency, school precedence, soul cost,
 * cooldown and existing payment/observation hooks remain independent. */
public final class GoetyAffinityPower {
    private GoetyAffinityPower(){}
    private static final Set<String> SCHOOLS=Set.of("none","necromancy","nether","ill","frost",
        "geomancy","wind","storm","abyss","wild","void");
    private static final String WAND="com.Polarice3.Goety.api.items.magic.IWand";

    public static void run(Object spell,LivingEntity caster,Level level,ItemStack wand,Runnable effect){
        float factor=1f;
        if(spell!=null&&caster instanceof ServerPlayer player&&level==player.level()&&
            wand!=null&&!wand.isEmpty()&&MxpPlayerPolicy.eligible(player)&&
            ModList.get().getModContainerById("goety")
                .filter(c->"3.2.3".equals(c.getModInfo().getVersion().toString())).isPresent()){
            var actions=new ArrayList<MagicAffinityCatalog.Action>();
            Object schools=MxpReflect.call(spell,"getSpellTypes");
            if(schools instanceof Iterable<?> types){
                for(Object type:types){
                    Object name=MxpReflect.call(type,"getBaseName");
                    if(name instanceof String school&&SCHOOLS.contains(school))
                        actions.add(new MagicAffinityCatalog.Action("school","goety:"+school));
                }
            }
            // A native event can replace the spell. Never classify the old
            // selected focus as the replacement spell's exact identity.
            if(MxpReflect.call(wand.getItem(),"getSpell",wand)==spell){
                Object raw=MxpReflect.staticCall(WAND,"getFocus",wand);
                if(raw instanceof ItemStack focus&&!focus.isEmpty()){
                    var id=BuiltInRegistries.ITEM.getKey(focus.getItem());
                    if(id!=null)actions.add(new MagicAffinityCatalog.Action("focus",id.toString()));
                }
            }
            if(!actions.isEmpty())
                factor=(float)MagicAffinityRuntime.potency(player,"goety",actions,1d);
        }
        // Even neutral nested casts shadow any outer frame; never let a
        // nonpersonal or unrelated effect inherit its factor.
        SpellExecutionMagnitude.run(spell,caster,level,wand,factor,effect);
    }
}
