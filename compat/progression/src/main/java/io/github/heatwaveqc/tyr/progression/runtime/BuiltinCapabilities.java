package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.WaterBreathingCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.PurificationCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.WaterWalkingCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.HungerCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.MovementCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.WitheringStareCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.InventoryCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.BlindnessOrdealCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.ReactionCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.DefensiveCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.OffensiveCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.ReactiveCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.AreaCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.EquipmentCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.CoreDamageCapabilities;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.InteractionCapabilities;

/** Engine composition root: adding a capability changes registration, not dispatch. */
final class BuiltinCapabilities {
    private BuiltinCapabilities() {}

    static void registerAll(CapabilityRegistry<EffectHandlers.Handler> registry) {
        // Dedicated native-service effects are schema-only, not no-op event bindings.
        io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas.registerAll(registry::registerBuiltinSchema);
        registry.registerBuiltinSchema("glass_touch",false,fx->{});
        registry.registerBuiltinSchema("bedrock_rest",false,fx->{});
        registry.registerBuiltinSchema("hunter_specialty",false,fx->{
            if(!fx.selector().startsWith("#")||!fx.weapon().isEmpty())
                throw new IllegalArgumentException("Hunter specialty requires a creature category tag");
        });
        registry.registerBuiltin("water_breathing",new WaterBreathingCapability(),
            EffectHandlers.BEFORE_PURIFICATION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("purification",new PurificationCapability(),
            EffectHandlers.PURIFICATION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("water_walk",new WaterWalkingCapability(),
            EffectHandlers.WATER_SURFACE,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("hunger_discipline",new HungerCapabilities.Discipline(),
            EffectHandlers.EXHAUSTION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("hunger_efficiency",new HungerCapabilities.Efficiency(),
            EffectHandlers.EXHAUSTION,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("monk_leap",new MovementCapabilities.Leap(),
            EffectHandlers.MOVEMENT,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("jump_bonus",new MovementCapabilities.JumpBonus(),
            EffectHandlers.MOVEMENT,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("fall_reduction",new MovementCapabilities.FallReduction(),
            EffectHandlers.MOVEMENT,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("momentum_glide",new MovementCapabilities.GlideAccess(),
            EffectHandlers.MOVEMENT,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("glide_control_bonus",new MovementCapabilities.GlideControl(),
            EffectHandlers.MOVEMENT,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("withering_stare",new WitheringStareCapability(),
            EffectHandlers.GAZE,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("reserved_fist",new InventoryCapabilities.ReservedFist(),
            EffectHandlers.RESERVED_FIST,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("armor_lock",new InventoryCapabilities.ArmorLock(),
            EffectHandlers.ARMOR_LOCK,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("treasure_hand",new InventoryCapabilities.TreasureHand(),
            EffectHandlers.TREASURE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("blindness_ordeal",new BlindnessOrdealCapability(),
            EffectHandlers.ORDEAL,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        ActiveActions.registerBuiltin(registry,"blink",
            new ActiveActions.Spec("Blink","Blink blocked, unavailable or cooling down"),new ReactionCapabilities.Blink());
        ActiveActions.registerBuiltin(registry,"surface_leap",
            new ActiveActions.Spec("Surface Leap","Surface leap blocked, unavailable or cooling down"),new io.github.heatwaveqc.tyr.progression.runtime.capabilities.SurfaceLeapCapability());
        registry.registerBuiltin("catch_arrows",new ReactionCapabilities.CatchArrows(),
            EffectHandlers.ARROW_REACTION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("lava_protection",new ReactionCapabilities.LavaProtection(),
            EffectHandlers.EARLY_DAMAGE,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("creeper_peace",new ReactionCapabilities.CreeperPeace(),
            EffectHandlers.EARLY_INTERACTION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("detection_range",new ReactionCapabilities.Detection(),
            EffectHandlers.DETECTION,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("faction_neutrality",new ReactionCapabilities.Neutrality(),
            EffectHandlers.NEUTRALITY,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("projectile_deflection",new DefensiveCapabilities.Deflection(),
            EffectHandlers.DEFENSIVE_PROJECTILE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("melee_reflection",new DefensiveCapabilities.Reflection(),
            EffectHandlers.DEFENSIVE_DAMAGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("delayed_regeneration",new DefensiveCapabilities.Regeneration(),
            EffectHandlers.REGENERATION,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("critical_hit",new OffensiveCapabilities.Critical(),
            EffectHandlers.OFFENSIVE_DAMAGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("damage_at_low_health",new OffensiveCapabilities.LowHealth(),
            EffectHandlers.OFFENSIVE_DAMAGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("backstab",new OffensiveCapabilities.Backstab(),
            EffectHandlers.OFFENSIVE_DAMAGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("hit_streak",new OffensiveCapabilities.HitStreak(),
            EffectHandlers.OFFENSIVE_DAMAGE,CapabilityRegistry.Multiplicity.EACH,EffectHandlers.POST_HIT);
        registry.registerBuiltin("status_on_hit",new ReactiveCapabilities.StatusHit(),
            EffectHandlers.POST_HIT,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("heal_on_hit",new ReactiveCapabilities.HealHit(),
            EffectHandlers.POST_HIT,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("status_on_hurt",new ReactiveCapabilities.StatusHurt(),
            EffectHandlers.POST_HURT,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("counter_attack",new ReactiveCapabilities.Counter(),
            EffectHandlers.POST_HURT,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("health_threshold_status",new ReactiveCapabilities.Threshold(),
            EffectHandlers.POST_THRESHOLD,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("heal_on_kill",new ReactiveCapabilities.HealKill(),
            EffectHandlers.POST_KILL,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("magnet",new AreaCapabilities.Magnet(),
            EffectHandlers.PERIODIC_AREA,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("status_pulse",new AreaCapabilities.Pulse(),
            EffectHandlers.PERIODIC_AREA,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("quarry_mark",new AreaCapabilities.Mark(),
            EffectHandlers.PERIODIC_AREA,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("area_pull",new AreaCapabilities.Pull(),
            EffectHandlers.PERIODIC_AREA,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("landing_shockwave",new AreaCapabilities.Landing(),
            EffectHandlers.LANDING_AREA,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("attribute",new EquipmentCapabilities.Attribute(),
            EffectHandlers.ATTRIBUTE_PROJECTION,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("gear_durability",new EquipmentCapabilities.Durability(),
            EffectHandlers.GEAR_DURABILITY,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("break_speed",new EquipmentCapabilities.MiningSpeed(),
            EffectHandlers.MINING_SPEED,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("harvest_tier",new EquipmentCapabilities.HarvestTier(),
            EffectHandlers.HARVEST_PERMISSION,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("melee_bonus",new CoreDamageCapabilities.Melee(),
            EffectHandlers.CORE_MELEE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("damage_bonus",new CoreDamageCapabilities.SourceDamage(),
            EffectHandlers.CORE_SOURCE_DAMAGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("damage_multiplier",new CoreDamageCapabilities.Resistance(),
            EffectHandlers.CORE_RESISTANCE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("evasion",new CoreDamageCapabilities.Evasion(),
            EffectHandlers.CORE_DODGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("direct_dodge",new CoreDamageCapabilities.Direct(),
            EffectHandlers.CORE_DODGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("fast_hands",new InteractionCapabilities.FastHands(),
            EffectHandlers.BOW_CHARGE,CapabilityRegistry.Multiplicity.EACH);
        registry.registerBuiltin("animal_friendship",new InteractionCapabilities.AnimalFriendship(),
            EffectHandlers.ANIMAL_INTERACTION,CapabilityRegistry.Multiplicity.EACH);
    }
}
