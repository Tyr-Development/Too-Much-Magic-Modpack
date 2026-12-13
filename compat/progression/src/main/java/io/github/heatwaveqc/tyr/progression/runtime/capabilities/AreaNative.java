package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.AreaPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.MagnetMotion;
import io.github.heatwaveqc.tyr.progression.runtime.AreaGuards;
import io.github.heatwaveqc.tyr.progression.runtime.ProcRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import io.github.heatwaveqc.tyr.progression.runtime.StatusRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.entity.EntityTypeTest;
import java.util.ArrayList;

/** Bounded native queries; no independent budget, no teleport, no loot reroll. */
final class AreaNative {
    private AreaNative(){}
    static int pulse(ServerPlayer p,int rank,AreaPolicy.Pulse c,int limit){
        if(c.scope()==AreaPolicy.Scope.SELF){StatusRuntime.apply(p,c.status());return 1;}
        double r=c.radius(rank);if(r<=0)return 0;
        var found=new ArrayList<LivingEntity>();
        p.serverLevel().getEntities(EntityTypeTest.forClass(LivingEntity.class),p.getBoundingBox().inflate(r),
            t->t!=p&&t.isAlive()&&t.distanceToSqr(p)<=r*r&&Selectors.entity(c.selector(),t)&&AreaGuards.areaAllowed(p,t)
                &&(c.scope()==AreaPolicy.Scope.QUARRY?quarry(p,t):c.scope()==AreaPolicy.Scope.HOSTILE?t instanceof Monster&&!(t instanceof TamableAnimal animal&&animal.isTame())&&!p.isAlliedTo(t):
                    (!(t instanceof Player)||c.alliedPlayers())
                    &&(p.isAlliedTo(t)||t instanceof TamableAnimal owned&&owned.isOwnedBy(p))),found,limit);
        found.forEach(t->StatusRuntime.apply(t,c.status()));return found.size();
    }
    private static boolean quarry(ServerPlayer p,LivingEntity t){
        return t!=p&&t.isAlive()&&!(t instanceof Player)&&!p.isAlliedTo(t)&&!(t instanceof TamableAnimal animal&&animal.isTame());
    }
    static int mark(ServerPlayer p,int rank,AreaPolicy.Mark c,int limit){
        double r=c.radius(rank);if(r<=0)return 0;
        var found=new ArrayList<LivingEntity>();
        p.serverLevel().getEntities(EntityTypeTest.forClass(LivingEntity.class),p.getBoundingBox().inflate(r),
            t->quarry(p,t)&&Selectors.entity(c.selector(),t)&&AreaGuards.areaAllowed(p,t)&&t.distanceToSqr(p)<=r*r,found,limit);
        LivingEntity best=null;double nearest=r*r;
        for(var t:found){
            var d=t.getEyePosition().subtract(p.getEyePosition());double ds=d.lengthSqr();
            if(ds>.01&&ds<nearest&&p.getLookAngle().dot(d.normalize())>=c.minLook()&&p.hasLineOfSight(t)){best=t;nearest=ds;}
        }
        if(best!=null)best.addEffect(new MobEffectInstance(MobEffects.GLOWING,c.duration(),0,true,false,true));
        return found.size();
    }
    static int motion(ServerPlayer p,String occurrence,int rank,AreaPolicy.Motion c,int limit,boolean pull){
        double r=c.radius(),force=c.force(rank);
        if(force<=0||limit<=0)return 0;
        var found=new ArrayList<LivingEntity>();
        p.serverLevel().getEntities(EntityTypeTest.forClass(LivingEntity.class),p.getBoundingBox().inflate(r),
            t->quarry(p,t)&&t instanceof Monster&&!(t instanceof net.minecraft.world.entity.boss.wither.WitherBoss)
                &&!(t instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon)&&t.distanceToSqr(p)<=r*r
                &&Selectors.entity(c.selector(),t)&&AreaGuards.areaAllowed(p,t)&&p.hasLineOfSight(t),found,limit);
        if(found.isEmpty()||!ProcRuntime.roll(p,occurrence,c.proc().cooldown(),c.proc().chance()))return found.size();
        for(var t:found){
            double dx=p.getX()-t.getX(),dz=p.getZ()-t.getZ(),distance=Math.hypot(dx,dz);
            if(distance<0.3)continue;
            double sign=pull?-1:1;
            t.knockback(c.strength(distance,rank,pull),sign*dx,sign*dz);
        }
        return found.size();
    }
    static int magnet(ServerPlayer p,int rank,AreaPolicy.Magnet c,int limit){
        if(p.isCrouching())return 0;
        double r=c.radius(rank);if(r<=0)return 0;
        var box=p.getBoundingBox().inflate(r);var items=new ArrayList<ItemEntity>();
        p.serverLevel().getEntities(EntityTypeTest.forClass(ItemEntity.class),box,
            item->item.isAlive()&&!item.hasPickUpDelay()&&item.distanceToSqr(p)<=r*r
              &&(item.getTarget()==null||item.getTarget().equals(p.getUUID()))
              &&Selectors.item(c.selector(),item.getItem())&&AreaGuards.magnetAllowed(p,item),items,limit);
        for(var item:items)attract(p,item);
        int left=limit-items.size();
        if(left>0&&c.moveXp()){
            var orbs=new ArrayList<ExperienceOrb>();
            p.serverLevel().getEntities(EntityTypeTest.forClass(ExperienceOrb.class),box,
                orb->orb.isAlive()&&orb.distanceToSqr(p)<=r*r,orbs,left);
            orbs.forEach(orb->attract(p,orb));return items.size()+orbs.size();
        }
        return items.size();
    }
    private static void attract(ServerPlayer p,net.minecraft.world.entity.Entity entity){
        var v=MagnetMotion.toward(entity.getX()-p.getX(),entity.getY()-p.getY(),entity.getZ()-p.getZ(),entity.horizontalCollision);
        if(v.x()!=0||v.y()!=0||v.z()!=0)entity.setDeltaMovement(v.x(),v.y(),v.z());
    }
}
