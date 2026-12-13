package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.EnvironmentalMath;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Generic data-driven reduction after armor/potions and before absorption. */
public final class EnvironmentalDefense {
    private EnvironmentalDefense(){}
    public static void reduce(LivingDamageEvent.Pre event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!p.isAlive()||p.isCreative()||
            p.isSpectator()||NewbieMode.isNewbie(p)||event.getNewDamage()<=0||
            event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))return;
        double multiplier=1;
        for(var a:EffectRuntime.active(p)){
            var fx=a.effect();
            if(!fx.type().equals("post_armor_damage_reduction")||
                !EffectRuntime.sourceMatches(fx.damageTag(),event.getSource()))continue;
            if(!fx.selector().isEmpty()&&!fx.selector().equals("*")&&
                !(event.getSource().getEntity() instanceof LivingEntity attacker&&Selectors.entity(fx.selector(),attacker)))continue;
            multiplier*=EnvironmentalMath.remainingMultiplier(fx.amountPerRank(),a.rank());
        }
        if(multiplier<1)event.setNewDamage((float)(event.getNewDamage()*multiplier));
    }
}
