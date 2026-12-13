package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.CoreDamagePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Retains the core damage family's historical matching, distinct from proc-only CombatMatch. */
final class CoreDamageNative {
    private CoreDamageNative(){}
    static double melee(ServerPlayer p,LivingIncomingDamageEvent event,Definition.Effect fx,int rank,CoreDamagePolicy.Melee c){
        return FormCombatContext.attack(p,event.getEntity(),event.getSource(),fx)
            &&Selectors.damageSource(fx.damageTag(),event.getSource())
            &&Selectors.entity(fx.selector(),event.getEntity())
            &&Selectors.item(fx.weapon(),p.getMainHandItem())?c.amount(rank):0;
    }
    static double source(ServerPlayer p,LivingIncomingDamageEvent event,Definition.Effect fx,ItemStack weapon,
                         boolean melee,boolean arrow,int rank,CoreDamagePolicy.SourceDamage c){
        if(!FormCombatContext.attack(p,event.getEntity(),event.getSource(),fx)||
            !Selectors.damageSource(fx.damageTag(),event.getSource()))return 0;
        if(!c.allows(melee,arrow,FormCombatContext.special(fx)))return 0;
        return Selectors.entity(fx.selector(),event.getEntity())&&Selectors.item(fx.weapon(),weapon)?c.amount(rank):0;
    }
    static double resistance(LivingIncomingDamageEvent event,int rank,CoreDamagePolicy.Resistance c){
        var source=event.getSource();
        return Selectors.damageSource(c.damageTag(),source)
            &&(c.selector().isEmpty()||c.selector().equals("*")||
                source.getEntity() instanceof LivingEntity attacker&&Selectors.entity(c.selector(),attacker))
            ?c.factor(rank):1;
    }
    static double evasion(LivingIncomingDamageEvent event,int rank,CoreDamagePolicy.Evasion c){
        return event.getSource().getEntity() instanceof LivingEntity attacker&&Selectors.entity(c.selector(),attacker)
            ?c.chance(rank):0;
    }
}
