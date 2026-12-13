package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.CreatureAffinityPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.taming.TamingRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.taming.TamePolicy;
import io.github.heatwaveqc.tyr.progression.state.ProgressionAttachments;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.raid.Raider;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.UUID;

/** Shared player/mob affinity predicates and bounded persistent per-aggressor retaliation. */
public final class CreatureAffinity {
    private CreatureAffinity(){}
    private static final String PAIRS="tyr_progression:affinity_retaliation";
    private static final String OVERFLOW="tyr_progression:affinity_retaliation_overflow";
    private static final String LEGACY_BY="tmm.alliances.provoked_by", LEGACY_UNTIL="tmm.alliances.provoked_until";
    private static TagKey<EntityType<?>> tag(String name){
        return TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath("tyr_progression",name));
    }
    private static final TagKey<EntityType<?>> BOSSES=tag("bosses"), MINIBOSSES=tag("minibosses"),
        LEGACY_BOSSES=tag("boss_exempt"), EXEMPT=tag("affinity_exempt");
    private static long now(Mob mob){return ((ServerLevel)mob.level()).getServer().overworld().getGameTime();}
    public static boolean exempt(Mob mob){
        if(mob.getType().is(BOSSES)||mob.getType().is(MINIBOSSES)||mob.getType().is(LEGACY_BOSSES)||mob.getType().is(EXEMPT)||
            mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss||
            mob instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon||
            mob instanceof net.minecraft.world.entity.monster.ElderGuardian||
            mob.getPersistentData().getBoolean("tyr_progression:affinity_exempt")||
            mob.isPassenger()||mob.isVehicle()||mob.getTeam()!=null||
            mob instanceof Raider r&&r.hasRaid()||
            mob instanceof TamableAnimal tame&&tame.isTame()||
            mob instanceof OwnableEntity owned&&owned.getOwnerUUID()!=null||
            TamingRuntime.hasCompanionReceipt(mob))return true;
        // Retain legacy explicit servant protection until every provider has a verified owner adapter.
        String id=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
        if(id.endsWith("_servant")||id.endsWith("_minion")||id.startsWith("summoned_"))return true;
        // Goety's shared IOwned contract is already consumed by Progression.
        // Preserve native command/defense even if an optional provider's owner is offline.
        if(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace().equals("goety")){
            try{
                Class<?> api=Class.forName("com.Polarice3.Goety.api.entities.IOwned");
                if(api.isInstance(mob)&&(api.getMethod("getOwnerId").invoke(mob)!=null||
                    api.getMethod("getTrueOwner").invoke(mob)!=null))return true;
            }catch(ReflectiveOperationException | RuntimeException | LinkageError failure){return true;}
        }
        return HunterNativePreyOwnership.excluded(mob);
    }
    public static boolean playerAffinity(Mob mob,ServerPlayer p){
        if(!p.isAlive()||p.isCreative()||p.isSpectator()||NewbieMode.isNewbie(p))return false;
        for(var a:ActiveEffects.type(p,"faction_neutrality")){
            var fx=a.effect();
            if(fx.type().equals("faction_neutrality")&&Selectors.entity(fx.selector(),mob))return true;
        }
        return false;
    }
    private static void remember(Mob mob,UUID aggressor){
        if(aggressor==null||aggressor.equals(mob.getUUID()))return;
        long now=now(mob), until=now+CreatureAffinityPolicy.RETALIATION_TICKS;
        var data=mob.getPersistentData();
        CompoundTag pairs=data.getCompound(PAIRS);
        for(String key:java.util.List.copyOf(pairs.getAllKeys()))
            if(!CreatureAffinityPolicy.fresh(now,pairs.getLong(key)))pairs.remove(key);
        String key=aggressor.toString();
        if(!pairs.contains(key)&&pairs.size()>=CreatureAffinityPolicy.MAX_AGGRESSORS){
            // Do not erase another aggressor's defense window on a crowded server.
            data.putLong(OVERFLOW,until);
        }else{
            pairs.putLong(key,until);
            data.put(PAIRS,pairs);
        }
    }
    public static boolean provoked(Mob mob,LivingEntity target){
        if(!(mob.level() instanceof ServerLevel))return false;
        long now=now(mob);var data=mob.getPersistentData();
        return CreatureAffinityPolicy.fresh(now,data.getLong(OVERFLOW))||
            CreatureAffinityPolicy.fresh(now,data.getCompound(PAIRS).getLong(target.getUUID().toString()))||
            data.hasUUID(LEGACY_BY)&&data.getUUID(LEGACY_BY).equals(target.getUUID())&&
                CreatureAffinityPolicy.fresh(now,data.getLong(LEGACY_UNTIL));
    }
    public static void incoming(LivingIncomingDamageEvent event){
        if(event.isCanceled()||event.getAmount()<=0||!(event.getEntity() instanceof Mob mob)||
            !(mob.level() instanceof ServerLevel)||!(event.getSource().getEntity() instanceof LivingEntity source))return;
        // Vanilla DamageSource entity is the projectile owner, not the projectile.
        remember(mob,source.getUUID());
        if(source instanceof OwnableEntity owned)remember(mob,owned.getOwnerUUID());
        if(source instanceof Mob companion&&TamingRuntime.hasCompanionReceipt(companion)){
            TamePolicy.decode(companion.getData(ProgressionAttachments.COMPANION.get()),companion.getUUID())
                .ifPresent(state->remember(mob,state.owner()));
        }
    }
}
