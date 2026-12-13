package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.DetectionPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.CreatureAffinityPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Registered target detection and neutrality settlement; shared persistent retaliation is mob-owned. */
final class AffinityRuntime {
    private AffinityRuntime(){}
    static boolean recent(Mob mob,ServerPlayer p){return CreatureAffinity.provoked(mob,p);}

    static void targetChange(ServerPlayer p,LivingChangeTargetEvent event){
        if(event.isCanceled()||event.getNewAboutToBeSetTarget()!=p||!(event.getEntity() instanceof Mob mob)||mob instanceof EnderDragon||mob instanceof WitherBoss||recent(mob,p))return;
        var contributions=new DetectionPolicy.Contributions();
        EffectHandlers.dispatch(p,EffectHandlers.DETECTION,(h,e,r)->h.contributeDetection(p,event,contributions,r));
        double follow=Double.NaN;
        if(contributions.usesNativeRange()&&mob.getAttribute(Attributes.FOLLOW_RANGE)!=null)
            follow=mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        double limit=contributions.limit(follow);
        if(Double.isFinite(limit)&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p)
                &&mob.getTarget()!=p&&mob.distanceToSqr(p)>limit*limit){
            event.setNewAboutToBeSetTarget(null);return;
        }
        if(!p.isAlive()||p.isCreative()||p.isSpectator()||NewbieMode.isNewbie(p)||CreatureAffinity.exempt(mob))return;
        boolean[] neutral={false};
        EffectHandlers.dispatch(p,EffectHandlers.NEUTRALITY,(h,e,r)->{
            if(!neutral[0])neutral[0]=h.neutralizes(p,event);
        });
        if(CreatureAffinityPolicy.suppress(neutral[0],false,recent(mob,p)))event.setNewAboutToBeSetTarget(null);
    }
}
