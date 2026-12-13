package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.util.List;
import java.util.Map;

/** Compatibility entry points and active occurrence value; behavior lives in dedicated owners. */
@Deprecated
public final class EffectRuntime {
    private EffectRuntime() {}
    public record Active(String id, Definition.Effect effect, int rank) implements CapabilityRegistry.RankedEffect {}

    public static List<Active> active(ServerPlayer player){return ActiveEffects.all(player);}
    static List<Active> activeRoute(ServerPlayer player,PathRegistry.Snapshot snapshot,String route){
        return ActiveEffects.route(player,snapshot,route);
    }
    public static List<Active> activeType(ServerPlayer player,String type){return ActiveEffects.type(player,type);}
    static List<Active> active(ServerPlayer player,Map<String,Definition.Path> paths){return ActiveEffects.all(player,paths);}
    public static boolean hasActive(ServerPlayer player,String type){return ActiveEffects.has(player,type);}

    /** Compatibility entry points for existing path/admin/provider callers. */
    public static void reconcile(ServerPlayer player){AttributeRuntime.reconcile(player);}
    public static void login(PlayerEvent.PlayerLoggedInEvent event){AttributeRuntime.login(event);}
    public static void logout(ServerPlayer player){AttributeRuntime.logout(player);}

    public static void cancelImmuneDamage(LivingIncomingDamageEvent event){CoreDamageRuntime.cancelImmuneDamage(event);}
    public static void incoming(LivingIncomingDamageEvent event){CoreDamageRuntime.incoming(event);}

    public static void useTick(ServerPlayer player,LivingEntityUseItemEvent.Tick event){InteractionRuntime.useTick(player,event);}
    public static boolean sourceMatches(String selector,DamageSource source){return Selectors.damageSource(selector,source);}

    public static void breakSpeed(PlayerEvent.BreakSpeed event){HarvestRuntime.breakSpeed(event);}
    public static void harvest(PlayerEvent.HarvestCheck event){HarvestRuntime.harvest(event);}
    static int requiredTier(BlockState state){return HarvestRuntime.requiredTier(state);}

    public static boolean animalFriendship(ServerPlayer player,PlayerInteractEvent.EntityInteract event){return InteractionRuntime.animalFriendship(player,event);}

    public static void tick(ServerPlayer player){EffectHandlers.tickRoute(player,EffectHandlers.GEAR_DURABILITY);}
}
