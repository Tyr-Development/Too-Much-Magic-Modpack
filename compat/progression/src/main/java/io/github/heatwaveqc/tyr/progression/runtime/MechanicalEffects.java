package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import java.util.function.BiPredicate;

/** Compatibility facade for existing providers and overlapping feature branches. */
@Deprecated
public final class MechanicalEffects {
    private MechanicalEffects(){}
    public static void registerAreaGuard(BiPredicate<ServerPlayer,LivingEntity> guard){AreaGuards.registerAreaGuard(guard);}
    public static void registerMagnetGuard(BiPredicate<ServerPlayer,ItemEntity> guard){AreaGuards.registerMagnetGuard(guard);}
    public static boolean areaAllowed(ServerPlayer p,LivingEntity target){return AreaGuards.areaAllowed(p,target);}
    static boolean usable(ServerPlayer p){return MechanicalCombatRuntime.usable(p);}
    public static void forget(ServerPlayer p){ProcRuntime.forget(p);HitStreakRuntime.forget(p);}
    public static void deflect(ServerPlayer p,ProjectileImpactEvent event){MechanicalCombatRuntime.deflect(p,event);}
    public static void incoming(LivingIncomingDamageEvent event){MechanicalCombatRuntime.incoming(event);}
    public static void postDamage(LivingDamageEvent.Post event){PostDamageRuntime.postDamage(event);}
    public static void kill(ServerPlayer p,LivingDeathEvent event){PostDamageRuntime.kill(p,event);}
    public static void tick(ServerPlayer p){AreaRuntime.tick(p);}
    public static void landing(LivingFallEvent event){AreaRuntime.landing(event);}
}
