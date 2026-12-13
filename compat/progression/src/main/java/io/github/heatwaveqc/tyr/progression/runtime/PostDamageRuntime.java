package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Native receipts are ordered by the original phase, then configured occurrence. */
final class PostDamageRuntime {
    private PostDamageRuntime(){}
    static void postDamage(LivingDamageEvent.Post event){
        if(event.getNewDamage()<=0)return;
        if(event.getEntity() instanceof ServerPlayer defender&&MechanicalCombatRuntime.usable(defender)){
            RegenerationRuntime.damaged(defender);
            EffectHandlers.dispatchLocated(defender,EffectHandlers.POST_THRESHOLD,(h,a)->{
                if(Selectors.damageSource(a.effect().damageTag(),event.getSource()))
                    h.postThreshold(defender,event,a.id(),a.rank());
            });
            react(defender,event);
        }
        if(!(event.getSource().getEntity() instanceof ServerPlayer p)||!MechanicalCombatRuntime.usable(p))return;
        EffectHandlers.dispatchLocated(p,EffectHandlers.POST_HIT,(h,a)->{
            if(CombatMatch.match(p,event.getEntity(),event.getSource(),a.effect()))
                h.postHit(p,event,a.id(),a.rank());
        });
    }
    private static void react(ServerPlayer owner,LivingDamageEvent.Post event){
        var source=event.getSource();
        if(!(source.getEntity() instanceof LivingEntity attacker)||attacker==owner||attacker instanceof Player||
            owner.isAlliedTo(attacker)||attacker instanceof TamableAnimal tame&&tame.isTame())return;
        EffectHandlers.dispatchLocated(owner,EffectHandlers.POST_HURT,(h,a)->{
            var fx=a.effect();
            if(!Selectors.entity(fx.selector(),attacker)||!Selectors.damageSource(fx.damageTag(),source))return;
            String delivery=fx.params().getOrDefault("delivery","any");
            if(delivery.equals("melee")&&source.getDirectEntity()!=attacker||
               delivery.equals("projectile")&&!(source.getDirectEntity() instanceof Projectile))return;
            h.postHurt(owner,attacker,event,a.id(),a.rank());
        });
    }
    static void kill(ServerPlayer p,LivingDeathEvent event){
        if(event.isCanceled()||!MechanicalCombatRuntime.usable(p))return;
        EffectHandlers.dispatchLocated(p,EffectHandlers.POST_KILL,(h,a)->{
            if(CombatMatch.match(p,event.getEntity(),event.getSource(),a.effect()))
                h.postKill(p,event,a.id(),a.rank());
        });
    }
}
