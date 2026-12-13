package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.DamageMultiplierPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.CoreDamagePolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Original core damage stages, independently from the later mechanical proc pipeline. */
final class CoreDamageRuntime {
    private CoreDamageRuntime(){}
    /** HIGHEST priority: true immunity must cancel before ordinary hurt observers. */
    static void cancelImmuneDamage(LivingIncomingDamageEvent event){
        if(event.isCanceled()||!(event.getEntity() instanceof ServerPlayer defender))return;
        EffectHandlers.dispatch(defender,EffectHandlers.CORE_RESISTANCE,(h,e,r)->{
            if(!event.isCanceled()&&DamageMultiplierPolicy.immune(h.resistanceFactor(event,r)))event.setCanceled(true);
        });
    }
    static void incoming(LivingIncomingDamageEvent event){
        if(event.getSource().getEntity() instanceof ServerPlayer attacker&&event.getSource().getDirectEntity()==attacker){
            var settlement=new CoreDamagePolicy.MeleeSettlement();
            EffectHandlers.dispatch(attacker,EffectHandlers.CORE_MELEE,(h,e,r)->settlement.contribute(h.meleeBonus(attacker,event,e,r)));
            if(settlement.changes())event.setAmount(settlement.amount(event.getAmount()));
        }
        if(event.getSource().getEntity() instanceof ServerPlayer owner){
            boolean melee=event.getSource().getDirectEntity()==owner;
            boolean arrow=event.getSource().getDirectEntity() instanceof AbstractArrow;
            // Weapon captured before eligibility traversal, as in the original stage.
            ItemStack weapon=melee?owner.getMainHandItem():
                (arrow?((AbstractArrow)event.getSource().getDirectEntity()).getWeaponItem():ItemStack.EMPTY);
            EffectHandlers.dispatch(owner,EffectHandlers.CORE_SOURCE_DAMAGE,(h,e,r)->{
                double add=h.sourceDamageBonus(owner,event,e,weapon,melee,arrow,r);
                if(add>0)event.setAmount(CoreDamagePolicy.addSource(event.getAmount(),add));
            });
        }
        if(event.getEntity() instanceof ServerPlayer defender){
            if(!event.isCanceled()){
                var dodge=new CoreDamagePolicy.DodgeSettlement();
                boolean direct=DirectDodge.eligible(defender,event.getSource());
                EffectHandlers.dispatch(defender,EffectHandlers.CORE_DODGE,(h,e,r)->dodge.contribute(h.dodgeChance(defender,event,direct,r)));
                if(dodge.rolls()&&dodge.succeeds(defender.getRandom().nextDouble())){
                    event.setCanceled(true);
                    if(direct)DodgeCounter.dodged(defender,event.getSource());
                    return;
                }
            }
            // Fresh live eligibility at this phase, not an early immunity snapshot.
            var resistance=new CoreDamagePolicy.ResistanceSettlement();
            EffectHandlers.dispatch(defender,EffectHandlers.CORE_RESISTANCE,(h,e,r)->resistance.contribute(h.resistanceFactor(event,r)));
            if(resistance.immune()){event.setCanceled(true);return;}
            if(resistance.changes())event.setAmount(resistance.amount(event.getAmount()));
        }
    }
}
