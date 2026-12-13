package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;

/** Bounded secondary lightning damage from a verified, charged native primary attack. */
public final class ElementalChain {
    private ElementalChain(){}
    private static final ResourceKey<net.minecraft.world.damagesource.DamageType> CHAIN=
        ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.parse("tyr_progression:elemental_chain"));
    private static boolean target(ServerPlayer p,LivingEntity t,EffectRuntime.Active a){
        return t!=p&&t.isAlive()&&!(t instanceof Player)
            &&!(t instanceof TamableAnimal tame&&tame.isTame())
            &&!(t instanceof OwnableEntity own&&own.getOwnerUUID()!=null)
            &&!p.isAlliedTo(t)&&!t.isAlliedTo(p)
            &&Selectors.entity(a.effect().selector(),t)&&MechanicalEffects.areaAllowed(p,t)
            &&p.hasLineOfSight(t);
    }
    public static EffectRuntime.Active select(ServerPlayer p,LivingEntity primary,float charge){
        return ActiveEffects.type(p,"elemental_chain").stream().filter(a->charge>=MechanicalSpec.number(a.effect().params(),"min_charge",0.98,0.5,1)
            &&target(p,primary,a))
            .max(Comparator.comparingDouble((EffectRuntime.Active a)->a.effect().amountPerRank()*a.rank())
                .thenComparing(EffectRuntime.Active::id)).orElse(null);
    }
    public static void release(ServerPlayer p,LivingEntity primary,Vec3 impact,EffectRuntime.Active selected){
        // Recheck ownership/activation; no client-provided target, no Player.attack recursion.
        if(impact==null||!p.getMainHandItem().isEmpty()||ActiveEffects.type(p,"elemental_chain").stream()
                .noneMatch(a->a.equals(selected)))return;
        var level=p.serverLevel();
        var type=level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(CHAIN);
        if(type.isEmpty())return;
        var source=new DamageSource(type.get(),p);
        double radius=MechanicalSpec.number(selected.effect().params(),"radius",6,1,8);
        int limit=MechanicalSpec.integer(selected.effect().params(),"max_targets",8,1,16);
        float damage=(float)Math.min(100,selected.effect().amountPerRank()*selected.rank());
        var box=new AABB(impact.x-radius,impact.y-radius,impact.z-radius,impact.x+radius,impact.y+radius,impact.z+radius);
        var nearby=level.getEntitiesOfClass(LivingEntity.class,box,t->t!=primary&&target(p,t,selected)
            &&t.position().distanceToSqr(impact)<=radius*radius);
        nearby.sort(Comparator.comparingDouble((LivingEntity t)->t.position().distanceToSqr(impact)).thenComparingInt(LivingEntity::getId));
        for(int i=0;i<Math.min(limit,nearby.size());i++){
            var t=nearby.get(i);
            if(!target(p,t,selected))continue;
            if(t.hurt(source,damage))level.sendParticles(ParticleTypes.ELECTRIC_SPARK,t.getX(),t.getY()+t.getBbHeight()/2,t.getZ(),8,.3,.3,.3,.1);
        }
    }
}
