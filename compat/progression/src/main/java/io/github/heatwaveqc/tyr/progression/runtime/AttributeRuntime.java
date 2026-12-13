package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.AttributeProjectionPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.HealthModifierPolicy;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Sole owner of native skill modifier projection and session-local transient bookkeeping. */
public final class AttributeRuntime {
    private AttributeRuntime(){}
    private static final Map<UUID,Map<ResourceLocation,String>> previousAttributes=new HashMap<>();
    private static Holder<Attribute> attribute(String id) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(id)).orElse(null);
    }
    private static AttributeModifier.Operation operation(String id) {
        return AttributeModifier.Operation.valueOf(id.toUpperCase(Locale.ROOT));
    }

    /** Reconcile skill-owned modifiers; max-health bonuses must survive vanilla health deserialization. */
    public static void reconcile(ServerPlayer player) {
        Map<ResourceLocation,String> desired = new HashMap<>();
        Map<ResourceLocation,AttributeModifier> desiredHealth = new HashMap<>();
        // Capture both live selections before replaying the first-book milestone, as the former
        // combined active list did; native Curios capacity is settled before attributes.
        var snapshot=io.github.heatwaveqc.tyr.progression.data.PathRegistry.snapshot();
        var attributes=ActiveEffects.route(player,snapshot,EffectHandlers.ATTRIBUTE_PROJECTION);
        var curios=ActiveEffects.type(player,snapshot,io.github.heatwaveqc.tyr.progression.runtime.curios.CurioSlotRuntime.EFFECT);
        io.github.heatwaveqc.tyr.progression.runtime.curios.CurioSlotRuntime.reconcile(player,curios);
        snapshot.capabilities().dispatchLocated(EffectHandlers.ATTRIBUTE_PROJECTION,attributes,(handler,active)->{
            var contribution=handler.attributeContribution(active.id(),active.rank());
            if(contribution==null)return;
            Holder<Attribute> attr = attribute(contribution.attribute());
            if (attr == null) return;
            AttributeInstance instance = player.getAttribute(attr);
            if (instance == null) return;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("tyr_progression",contribution.occurrence());
            double amount = contribution.amount();
            AttributeModifier.Operation op = operation(contribution.operation());
            if (attr.equals(Attributes.MAX_HEALTH)) {
                // Only this attribute needs early vanilla save/load persistence.
                // The saved modifier is still conditional on the authoritative active skill.
                if (amount != 0) {
                    ResourceLocation healthId = ResourceLocation.fromNamespaceAndPath(
                        "tyr_progression",HealthModifierPolicy.path(contribution.occurrence()));
                    desiredHealth.put(healthId,new AttributeModifier(healthId,amount,op));
                }
                return;
            }
            AttributeModifier old = instance.getModifier(id);
            if (old != null && AttributeProjectionPolicy.changed(old.amount(),old.operation(),amount,op)) {
                instance.removeModifier(id);
                old = null;
            }
            if (old == null && amount != 0)
                instance.addTransientModifier(new AttributeModifier(id,amount,op));
            desired.put(id,contribution.attribute());
        });
        Map<ResourceLocation,String> previous = previousAttributes.getOrDefault(player.getUUID(),Map.of());
        AttributeProjectionPolicy.stale(previous,desired).forEach((id,attrName) -> {
            Holder<Attribute> holder = attribute(attrName);
            AttributeInstance instance = holder == null ? null : player.getAttribute(holder);
            if (instance != null) instance.removeModifier(id);
        });
        previousAttributes.put(player.getUUID(),desired);
        reconcileHealth(player,desiredHealth);
    }

    /**
     * Recover owned modifiers from the attribute itself, not a session cache.
     * Update only our reserved family, never other mods' modifiers or the base.
     * Preserve absolute HP across a recalculation, capped at the final maximum.
     */
    private static void reconcileHealth(ServerPlayer player,Map<ResourceLocation,AttributeModifier> desired) {
        AttributeInstance instance = player.getAttribute(Attributes.MAX_HEALTH);
        if (instance == null) return;
        float before = player.getHealth();
        boolean changed = false;
        for (AttributeModifier old : List.copyOf(instance.getModifiers())) {
            ResourceLocation id = old.id();
            if (HealthModifierPolicy.owns(id.getNamespace(),id.getPath()) && !desired.containsKey(id)) {
                instance.removeModifier(id);
                changed = true;
            }
        }
        for (AttributeModifier modifier : desired.values()) {
            AttributeModifier old = instance.getModifier(modifier.id());
            if (old == null || AttributeProjectionPolicy.changed(old.amount(),old.operation(),modifier.amount(),modifier.operation())) {
                instance.addOrReplacePermanentModifier(modifier);
                changed = true;
            }
        }
        if (changed && before > 0 && player.isAlive()) {
            float target = HealthModifierPolicy.clamp(before,player.getMaxHealth());
            if (player.getHealth() != target) player.setHealth(target);
        }
    }

    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reconcile(player);
    }

    public static void logout(ServerPlayer player) {
        // Capture the current eligibility/rank even if the periodic refresh has
        // not run yet. The health family stays in the vanilla attribute save.
        reconcile(player);
        Map<ResourceLocation,String> previous = previousAttributes.remove(player.getUUID());
        if (previous == null) return;
        previous.forEach((id,name) -> {
            Holder<Attribute> holder = attribute(name);
            AttributeInstance instance = holder == null ? null : player.getAttribute(holder);
            if (instance != null) instance.removeModifier(id);
        });
    }


    static void serverStopped(ServerStoppedEvent event){previousAttributes.clear();}
}
