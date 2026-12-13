package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.ReactivePolicy;
import io.github.heatwaveqc.tyr.progression.runtime.ProcRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.StatusRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.AreaGuards;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

final class ReactiveNative {
    private ReactiveNative(){}
    static void hit(ServerPlayer p,LivingDamageEvent.Post event,String id,int rank,ReactivePolicy.Status c){
        if(event.getEntity().isAlive()&&ProcRuntime.roll(p,id,c.proc().cooldown(),c.chance(rank)))
            StatusRuntime.apply(event.getEntity(),c.status());
    }
    static void hurt(ServerPlayer p,LivingEntity attacker,String id,int rank,ReactivePolicy.Hurt c){
        var s=c.status();
        if(ProcRuntime.roll(p,id,s.proc().cooldown(),s.chance(rank)))
            StatusRuntime.apply(c.self()?p:attacker,s.status());
    }
    static void threshold(ServerPlayer p,LivingDamageEvent.Post event,String id,int rank,ReactivePolicy.Threshold c){
        var s=c.status();
        if(c.crossed(p.getHealth(),p.getMaxHealth(),event.getNewDamage())&&ProcRuntime.roll(p,id,s.proc().cooldown(),s.chance(rank)))
            StatusRuntime.apply(p,s.status());
    }
    static void heal(ServerPlayer p,LivingEntity target,float damage,String id,int rank,ReactivePolicy.Heal c){
        if(!ProcRuntime.roll(p,id,c.proc().cooldown(),c.proc().chance()))return;
        double n=c.healing(rank,target.getMaxHealth(),damage);
        if(n>0)p.heal((float)n);
    }
    static void counter(ServerPlayer p,LivingEntity attacker,LivingDamageEvent.Post event,String id,int rank,ReactivePolicy.Counter c){
        if(!(attacker instanceof Monster)||event.getSource().getDirectEntity()!=attacker||!attacker.isAlive()||!AreaGuards.areaAllowed(p,attacker))return;
        if(ProcRuntime.roll(p,id,c.proc().cooldown(),c.proc().chance()))
            attacker.hurt(p.damageSources().magic(),c.damage(rank));
    }
}
