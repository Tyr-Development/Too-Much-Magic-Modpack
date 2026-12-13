package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;

/**
 * Mod-to-mod extension seam. A custom effect handler is written ONCE; a datapack can
 * then instantiate it on any path/skill with rank, conditions and string parameters.
 * This is trusted Java registration, never script execution from player/config JSON.
 */
public final class EffectHandlers {
    private EffectHandlers() {}
    private static final CapabilityRegistry<Handler> REGISTRY =
        new CapabilityRegistry<>(id->false,effect->{});
    static final String BEFORE_PURIFICATION="before_purification";
    static final String PURIFICATION="purification_tick";
    static final String WATER_SURFACE="water_surface_tick";
    static final String EXHAUSTION="exhaustion_contributions";
    static final String MOVEMENT="movement_contributions";
    static final String GAZE="gaze_tick";
    static final String RESERVED_FIST="reserved_fist_phase";
    static final String ARMOR_LOCK="armor_lock_phase";
    static final String ORDEAL="ordeal_phase";
    static final String TREASURE="treasure_query";
    static final String ARROW_REACTION="arrow_reaction";
    static final String EARLY_DAMAGE="early_damage";
    static final String EARLY_INTERACTION="early_interaction";
    static final String DETECTION="detection_contributions";
    static final String NEUTRALITY="neutrality_query";
    static final String DEFENSIVE_PROJECTILE="mechanical_defensive_projectile";
    static final String DEFENSIVE_DAMAGE="mechanical_defensive_damage";
    static final String REGENERATION="mechanical_regeneration";
    static final String OFFENSIVE_DAMAGE="mechanical_offensive_damage";
    static final String POST_THRESHOLD="mechanical_post_threshold";
    static final String POST_HURT="mechanical_post_hurt";
    static final String POST_HIT="mechanical_post_hit";
    static final String POST_KILL="mechanical_post_kill";
    static final String PERIODIC_AREA="mechanical_periodic_area";
    static final String LANDING_AREA="mechanical_landing_area";
    static final String ATTRIBUTE_PROJECTION="attribute_projection";
    static final String GEAR_DURABILITY="gear_durability_tick";
    static final String MINING_SPEED="mining_speed_contributions";
    static final String HARVEST_PERMISSION="harvest_permission";
    static final String CORE_MELEE="core_melee_bonus";
    static final String CORE_SOURCE_DAMAGE="core_source_damage";
    static final String CORE_DODGE="core_dodge";
    static final String CORE_RESISTANCE="core_resistance";
    static final String BOW_CHARGE="bow_charge_contributions";
    static final String ANIMAL_INTERACTION="animal_interaction";
    static { BuiltinCapabilities.registerAll(REGISTRY); }

    public interface Handler {
        default void tick(ServerPlayer player, Definition.Effect effect, int rank) {}
        default double bowChargeBonus(ItemStack used,int rank){return 0;}
        default boolean animalInteractionMatches(net.minecraft.world.entity.animal.Animal animal){return false;}
        default double meleeBonus(ServerPlayer p,LivingIncomingDamageEvent event,Definition.Effect effect,int rank){return 0;}
        default double sourceDamageBonus(ServerPlayer p,LivingIncomingDamageEvent event,Definition.Effect effect,
            ItemStack capturedWeapon,boolean melee,boolean arrow,int rank){return 0;}
        default double dodgeChance(ServerPlayer p,LivingIncomingDamageEvent event,boolean direct,int rank){return 0;}
        default double resistanceFactor(LivingIncomingDamageEvent event,int rank){return 1;}
        default io.github.heatwaveqc.tyr.progression.foundation.AttributeProjectionPolicy.Contribution attributeContribution(String occurrence,int rank){return null;}
        default double miningBonus(ServerPlayer p,PlayerEvent.BreakSpeed event,Definition.Effect effect,int rank){return 0;}
        default boolean grantsHarvest(ServerPlayer p,net.minecraft.world.level.block.state.BlockState state,int required,int rank){return false;}
        default io.github.heatwaveqc.tyr.progression.foundation.AreaScheduler.Operation areaOperation(ServerPlayer p,String occurrence,int rank){return null;}
        default io.github.heatwaveqc.tyr.progression.foundation.AreaScheduler.Operation landingOperation(ServerPlayer p,LivingFallEvent event,String occurrence,int rank){return null;}
        default void defensiveProjectile(ServerPlayer player,ProjectileImpactEvent event,String occurrence,int rank){}
        default void defensiveDamage(ServerPlayer player,LivingIncomingDamageEvent event,String occurrence,int rank){}
        default double regeneration(int tick,long now,long hurt,int rank){return 0;}
        /** One contribution to the late offensive settlement, after shared matching. */
        default double offensiveMultiplier(ServerPlayer player,LivingIncomingDamageEvent event,String occurrence,int rank){return 1;}
        /** Positive, matched native post-damage receipt. */
        default void postHit(ServerPlayer player,net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event,String occurrence,int rank){}
        default void postThreshold(ServerPlayer player,net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event,String occurrence,int rank){}
        default void postHurt(ServerPlayer player,net.minecraft.world.entity.LivingEntity attacker,net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event,String occurrence,int rank){}
        default void postKill(ServerPlayer player,LivingDeathEvent event,String occurrence,int rank){}
        default boolean invoke(ServerPlayer player,Definition.Effect effect,int rank){return false;}
        default void contributeDetection(ServerPlayer player,LivingChangeTargetEvent event,
            io.github.heatwaveqc.tyr.progression.foundation.DetectionPolicy.Contributions c,int rank){}
        default boolean neutralizes(ServerPlayer player,LivingChangeTargetEvent event){return false;}
        default void pickup(ServerPlayer player,net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre event) {}
        default boolean matchesBlock(net.minecraft.world.level.block.state.BlockState state){return false;}
        /** Contribute to the shared exhaustion settlement; never write player state here. */
        default void contributeExhaustion(io.github.heatwaveqc.tyr.progression.foundation.HungerExhaustion.Contributions contributions,int rank) {}
        /** Shared movement inputs, with the native event write owned by the host service. */
        default void contributeMovement(io.github.heatwaveqc.tyr.progression.foundation.MovementPolicy.Contributions contributions,int rank) {}
        default void incoming(ServerPlayer owner, LivingIncomingDamageEvent event,
                              Definition.Effect effect, int rank) {}
        default void harvest(ServerPlayer player, PlayerEvent.HarvestCheck event,
                             Definition.Effect effect, int rank) {}
        default void breakSpeed(ServerPlayer player, PlayerEvent.BreakSpeed event,
                                Definition.Effect effect, int rank) {}
        default void blockBreak(ServerPlayer player, BlockEvent.BreakEvent event,
                                Definition.Effect effect, int rank) {}
        default void kill(ServerPlayer player, LivingDeathEvent event,
                          Definition.Effect effect, int rank) {}
        default void foodConsumed(ServerPlayer player, ItemStack food,
                                  Definition.Effect effect, int rank) {}
        default void useTick(ServerPlayer player, LivingEntityUseItemEvent.Tick event,
                             Definition.Effect effect, int rank) {}
        default void entityInteract(ServerPlayer player, PlayerInteractEvent.EntityInteract event,
                                    Definition.Effect effect, int rank) {}
        default void blockDrops(ServerPlayer player, BlockDropsEvent event,
                                Definition.Effect effect, int rank) {}
        default void projectileImpact(ServerPlayer player, ProjectileImpactEvent event,
                                      Definition.Effect effect, int rank) {}
        default void equipmentChange(ServerPlayer player, LivingEquipmentChangeEvent event,
                                     Definition.Effect effect, int rank) {}
        default void targetChange(ServerPlayer player, LivingChangeTargetEvent event,
                                  Definition.Effect effect, int rank) {}
        default void jump(ServerPlayer player, LivingEvent.LivingJumpEvent event,
                          Definition.Effect effect, int rank) {}
        default void fall(ServerPlayer player, LivingFallEvent event,
                          Definition.Effect effect, int rank) {}
    }

    /**
     * Game adapter for a typed capability. Decode/bind run during data reload,
     * not on player events. Handlers may capture immutable configuration only.
     */
    public interface Capability<C> extends CapabilityRegistry.Capability<C,Handler> {}

    public static CapabilityRegistry<Handler> registry() { return REGISTRY; }

    public static void register(String id, Handler handler) { REGISTRY.register(id, handler); }

    public static <C> void registerCapability(String id, Capability<C> capability) {
        REGISTRY.registerCapability(id, capability);
    }

    public static boolean known(String id) { return REGISTRY.known(id); }

    private static void dispatch(ServerPlayer player, CapabilityRegistry.Invoker<Handler> call) {
        dispatch(player,CapabilityRegistry.DEFAULT_ROUTE,call);
    }

    static void dispatch(ServerPlayer player,String route,CapabilityRegistry.Invoker<Handler> call) {
        var snapshot=PathRegistry.snapshot();
        if(!snapshot.capabilities().hasRoute(route))return;
        snapshot.capabilities().dispatch(route,ActiveEffects.route(player,snapshot,route),call);
    }

    static void dispatchLocated(ServerPlayer player,String route,CapabilityRegistry.LocatedInvoker<Handler,EffectRuntime.Active> call){
        var snapshot=PathRegistry.snapshot();
        if(!snapshot.capabilities().hasRoute(route))return;
        snapshot.capabilities().dispatchLocated(route,ActiveEffects.route(player,snapshot,route),call);
    }

    /** A tick route executes at its explicit pipeline stage, not at the default stage. */
    static void tickRoute(ServerPlayer player,String route){
        dispatch(player,route,(h,e,r)->h.tick(player,e,r));
    }
    static void reservedPickup(ServerPlayer p,net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre event){
        dispatch(p,RESERVED_FIST,(h,e,r)->h.pickup(p,event));
    }

    public static void tick(ServerPlayer player) {
        dispatch(player,(h,e,r) -> h.tick(player,e,r));
    }
    public static void incoming(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim)
            dispatch(victim,(h,e,r) -> h.incoming(victim,event,e,r));
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && attacker != event.getEntity())
            dispatch(attacker,(h,e,r) -> h.incoming(attacker,event,e,r));
    }
    public static void harvest(ServerPlayer player, PlayerEvent.HarvestCheck event) {
        dispatch(player,(h,e,r) -> h.harvest(player,event,e,r));
    }
    public static void breakSpeed(ServerPlayer player, PlayerEvent.BreakSpeed event) {
        dispatch(player,(h,e,r) -> h.breakSpeed(player,event,e,r));
    }
    public static void blockBreak(ServerPlayer player, BlockEvent.BreakEvent event) {
        dispatch(player,(h,e,r) -> h.blockBreak(player,event,e,r));
    }
    public static void kill(ServerPlayer player, LivingDeathEvent event) {
        dispatch(player,(h,e,r) -> h.kill(player,event,e,r));
    }
    public static void foodConsumed(ServerPlayer player, ItemStack item) {
        dispatch(player,(h,e,r) -> h.foodConsumed(player,item,e,r));
    }
    public static void useTick(ServerPlayer player, LivingEntityUseItemEvent.Tick event) {
        dispatch(player,(h,e,r) -> h.useTick(player,event,e,r));
    }
    public static void entityInteract(ServerPlayer player, PlayerInteractEvent.EntityInteract event) {
        dispatch(player,(h,e,r) -> h.entityInteract(player,event,e,r));
    }
    public static void blockDrops(ServerPlayer player, BlockDropsEvent event) {
        dispatch(player,(h,e,r) -> h.blockDrops(player,event,e,r));
    }
    public static void projectileImpact(ServerPlayer player, ProjectileImpactEvent event) {
        dispatch(player,(h,e,r) -> h.projectileImpact(player,event,e,r));
    }
    public static void equipmentChange(ServerPlayer player, LivingEquipmentChangeEvent event) {
        dispatch(player,(h,e,r) -> h.equipmentChange(player,event,e,r));
    }
    public static void targetChange(ServerPlayer player, LivingChangeTargetEvent event) {
        dispatch(player,(h,e,r) -> h.targetChange(player,event,e,r));
    }
    public static void jump(ServerPlayer player, LivingEvent.LivingJumpEvent event) {
        dispatch(player,(h,e,r) -> h.jump(player,event,e,r));
    }
    public static void fall(ServerPlayer player, LivingFallEvent event) {
        dispatch(player,(h,e,r) -> h.fall(player,event,e,r));
    }
}
