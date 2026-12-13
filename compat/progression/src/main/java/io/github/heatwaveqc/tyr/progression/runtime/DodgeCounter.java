package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Counter only after an actual successful native direct-melee dodge.
 * A deferred single physical hit avoids re-entering the canceled attack. */
public final class DodgeCounter {
    private DodgeCounter(){}
    private record Pending(LivingEntity attacker,String effectId,long expires){}
    private static final Map<ServerPlayer,Pending> PENDING=new WeakHashMap<>();
    private static final ThreadLocal<Boolean> ACTIVE=ThreadLocal.withInitial(()->false);
    public static void register(){
        NeoForge.EVENT_BUS.addListener(DodgeCounter::tick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e)->PENDING.clear());
    }
    static void forget(ServerPlayer player){PENDING.remove(player);}
    private static boolean eligible(ServerPlayer player,LivingEntity target){
        return MxpPlayerPolicy.eligible(player)&&player.isAlive()&&!NewbieMode.isNewbie(player)
            &&!FeignDeath.active(player)&&target instanceof Monster&&target.isAlive()
            &&target.level()==player.level()&&!player.isAlliedTo(target)&&!target.isAlliedTo(player)
            &&player.distanceToSqr(target)<=Math.pow(Math.min(16,player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE)),2)
            &&player.hasLineOfSight(target)&&MechanicalEffects.areaAllowed(player,target);
    }
    private static String key(String id){
        return "tyr_progression:dodge_counter/"+UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
    }
    private static long ready(ServerPlayer p,String id){
        try{return Long.parseLong(ProgressionApi.mode(p,key(id),"0"));}
        catch(NumberFormatException bad){return Long.MAX_VALUE;}
    }
    private static EffectRuntime.Active strongest(ServerPlayer p,LivingEntity target){
        long now=p.server.overworld().getGameTime();
        return ActiveEffects.type(p,"dodge_counter").stream().filter(a->Selectors.entity(a.effect().selector(),target)&&now>=ready(p,a.id()))
            .max(Comparator.comparingDouble((EffectRuntime.Active a)->a.effect().amountPerRank()*a.rank())
                .thenComparing(EffectRuntime.Active::id)).orElse(null);
    }
    public static void dodged(ServerPlayer p,DamageSource source){
        if(ACTIVE.get()||!(source.getEntity() instanceof LivingEntity attacker)
            ||source.getDirectEntity()!=attacker||!DirectDodge.eligible(p,source)
            ||!eligible(p,attacker)||PENDING.containsKey(p))return;
        var effect=strongest(p,attacker);if(effect==null)return;
        PENDING.put(p,new Pending(attacker,effect.id(),p.server.overworld().getGameTime()+2));
    }
    private static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        var pending=PENDING.remove(p);if(pending==null)return;
        long now=p.server.overworld().getGameTime();
        if(now>pending.expires()||!eligible(p,pending.attacker()))return;
        var a=strongest(p,pending.attacker());
        if(a==null||!a.id().equals(pending.effectId()))return;
        double fraction=Math.min(1,a.effect().amountPerRank()*a.rank());
        double raw=p.getAttributeValue(Attributes.ATTACK_DAMAGE)*fraction;
        if(!Double.isFinite(raw)||raw<=0)return;
        int delay=MechanicalSpec.integer(a.effect().params(),"cooldown_ticks",20,1,1200);
        if(!ProgressionApi.setMode(p,key(a.id()),Long.toString(now+delay)))return;
        ACTIVE.set(true);
        try{pending.attacker().hurt(p.damageSources().playerAttack(p),(float)Math.min(1_000_000,raw));}
        finally{ACTIVE.remove();}
    }
}
