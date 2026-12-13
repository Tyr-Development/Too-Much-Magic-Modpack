package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.NativeSpecialtyMath;
import io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.fml.ModList;

/** Read-only addition at the native armor-pierce query; no transient attacker modifiers. */
public final class ScopedArmorPierce {
    private ScopedArmorPierce(){}
    public static double value(LivingEntity actor,Holder<Attribute> attribute,LivingEntity target,DamageSource source,double original){
        if(!(actor instanceof ServerPlayer p)||!p.isAlive()||p.isCreative()||p.isSpectator()||
            p instanceof net.neoforged.neoforge.common.util.FakePlayer||NewbieMode.isNewbie(p)||
            p.getServer()==null||!p.getServer().isSameThread()||
            p.getServer().getPlayerList().getPlayer(p.getUUID())!=p||source.getEntity()!=p||
            target==p||target.level()!=p.level()||
            !attribute.unwrapKey().map(k->k.location().toString().equals("apothic_attributes:armor_pierce")).orElse(false)||
            !ModList.get().getModContainerById("apothic_attributes").filter(m->m.getModInfo().getVersion().toString().equals("2.11.0")).isPresent())return original;
        double bonus=0;
        for(var a:ActiveEffects.type(p,"scoped_armor_pierce")){
            var fx=a.effect();
            if(fx.type().equals("scoped_armor_pierce")&&Selectors.damageSource(fx.damageTag(),source)&&
                Selectors.entity(fx.selector(),target)&&FormCombatContext.attack(p,target,source,fx))
                bonus+=Math.max(0,fx.amountPerRank()*a.rank());
        }
        return NativeSpecialtyMath.pierce(original,bonus);
    }
}
