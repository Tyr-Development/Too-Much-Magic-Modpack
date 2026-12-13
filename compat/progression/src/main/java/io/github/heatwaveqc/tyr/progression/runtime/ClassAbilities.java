package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** Compatibility-only facade for downstream callers and overlapping feature branches. */
@Deprecated
public final class ClassAbilities {
    private ClassAbilities() {}
    public static boolean unlocked(ServerPlayer p,String type){return EffectRuntime.hasActive(p,type);}

    // Compatibility facade for existing callers; registered mode definitions own policy.
    public static boolean toggle(ServerPlayer p,String what){return ModeRuntime.toggle(p,what);}
    public static java.util.Set<String> adminModeKeys(){return ModeRuntime.keys();}
    public static String adminDefault(String type){return ModeRuntime.spec(type).defaultValue();}
    public static java.util.Set<String> adminValues(String type){return ModeRuntime.spec(type).values();}
    public static boolean adminUnlocked(ServerPlayer p,String type){return ModeRuntime.unlocked(p,type);}
    public static void adminSetMode(ServerPlayer p,String type,String expected,String desired){ModeRuntime.adminSet(p,type,expected,desired);}
    public static String mode(ServerPlayer p,String type){return ModeRuntime.value(p,ModeRuntime.keys().contains(type)?type:"treasure");}
    public static void pickup(ServerPlayer p,ItemEntityPickupEvent.Pre event){EffectHandlers.reservedPickup(p,event);}

    public static void tick(ServerPlayer p){CapabilityTickPipeline.tick(p);}

    /** Compatibility facade; shared movement settlement owns native writes. */
    public static void jump(ServerPlayer p, LivingEvent.LivingJumpEvent event) {
        MovementRuntime.jump(p);
    }

    public static void creditedKill(ServerPlayer p,LivingDeathEvent event){OrdealRuntime.kill(p,event);}

    public static void fall(ServerPlayer p,LivingFallEvent event) {
        MovementRuntime.fall(p,event);
    }

    public static boolean blink(ServerPlayer p){return ActiveActions.invoke(p,"blink");}
    public static void arrowImpact(ServerPlayer p,ProjectileImpactEvent event){CombatRuntime.arrowImpact(p,event);}
    public static void incoming(LivingIncomingDamageEvent event){CombatRuntime.incoming(event);}
    public static boolean isRecentRetaliation(Mob mob,ServerPlayer p){return AffinityRuntime.recent(mob,p);}
    public static void targetChange(ServerPlayer p,LivingChangeTargetEvent event){AffinityRuntime.targetChange(p,event);}
    public static boolean entityInteract(ServerPlayer p,PlayerInteractEvent.EntityInteract event){return CombatRuntime.interact(p,event);}
    public static void forget(ServerPlayer p) {
        ModeRuntime.forget(p);
    }
}
