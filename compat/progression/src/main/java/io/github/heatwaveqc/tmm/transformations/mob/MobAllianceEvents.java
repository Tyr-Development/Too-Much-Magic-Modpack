package io.github.heatwaveqc.tmm.transformations.mob;

import io.github.heatwaveqc.tmm.transformations.TransformationsMod;
import io.github.heatwaveqc.tyr.progression.runtime.CreatureAffinity;
import io.github.heatwaveqc.tyr.progression.runtime.CreatureFriendship;
import io.github.heatwaveqc.tyr.progression.foundation.CreatureAffinityPolicy;
import io.github.heatwaveqc.tmm.transformations.adapters.JAWRVampireProbe;
import io.github.heatwaveqc.tmm.transformations.adapters.GoetyLichProbe;
import io.github.heatwaveqc.tmm.transformations.adapters.ForbiddenMagicLichProbe;
import io.github.heatwaveqc.tmm.transformations.core.Observation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Cross-mod mob neutrality, without altering damage, drops or native AI goals.
 * Applies to the vanilla undead entity tag and explicit cross-mod tags.
 * The two dragon relationships are tag-driven and become operative when
 * actual dragon entity types are assigned by a future mod integration.
 */
public final class MobAllianceEvents {

    private static final TagKey<EntityType<?>> EXTRA_UNDEAD = tag("undead_extra");
    private static final TagKey<EntityType<?>> FAE = tag("fae");
    private static final TagKey<EntityType<?>> DEMONS = tag("demon");
    private static final TagKey<EntityType<?>> AQUATIC = tag("aquatic");
    private static final TagKey<EntityType<?>> SEA_DRAGONS = tag("sea_dragons");
    private static final TagKey<EntityType<?>> FOREST_DRAGONS = tag("forest_dragons");
    private static final TagKey<EntityType<?>> CAVE_DRAGONS = tag("cave_dragons");
    private static final TagKey<EntityType<?>> BOSS_EXEMPT = tag("boss_exempt");

    private MobAllianceEvents() {}

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(TransformationsMod.MOD_ID, name));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MobAllianceEvents::onTarget);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,CreatureAffinity::incoming);
        NeoForge.EVENT_BUS.addListener(MobAllianceEvents::onMobTick);
        NeoForge.EVENT_BUS.addListener(MobAllianceEvents::onServerStarted);
    }

    private static boolean undead(Mob mob) {
        return mob.getType().is(EntityTypeTags.UNDEAD)
                || mob.getType().is(EXTRA_UNDEAD);
    }

    private static boolean fae(LivingEntity entity) {
        return entity.getType().is(FAE) && !entity.getType().is(BOSS_EXEMPT);
    }

    private static final JAWRVampireProbe VAMPIRE = new JAWRVampireProbe();
    private static final GoetyLichProbe GOETY_LICH = new GoetyLichProbe();
    private static final ForbiddenMagicLichProbe FORBIDDEN_LICH = new ForbiddenMagicLichProbe();

    /** Grant no neutrality if native attachment state is absent or unreadable. */
    private static boolean vampireOrLich(ServerPlayer player) {
        return VAMPIRE.observe(player) == Observation.PRESENT
                || GOETY_LICH.observe(player) == Observation.PRESENT
                || FORBIDDEN_LICH.observe(player) == Observation.PRESENT;
    }

    private static boolean shouldDropTarget(Mob mob, LivingEntity target,boolean includePathAffinity) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel)||!mob.isAlive()||!target.isAlive()) return false;
        // Permanent personal friendship precedes temporary faction retaliation.
        if(CreatureFriendship.protects(mob,target))return true;
        boolean protectedPlayer = target instanceof ServerPlayer player &&
            ((undead(mob) && vampireOrLich(player)) || includePathAffinity&&CreatureAffinity.playerAffinity(mob,player));
        // These are actual MOB subtype tags, never player entity tags. Player form
        // affinity is only through the active effect and its native eligibility.
        boolean forestAffinity =
            (mob.getType().is(FOREST_DRAGONS) && fae(target)) ||
            (fae(mob) && target.getType().is(FOREST_DRAGONS));
        boolean caveAffinity =
            (mob.getType().is(CAVE_DRAGONS) && target.getType().is(DEMONS)) ||
            (mob.getType().is(DEMONS) && target.getType().is(CAVE_DRAGONS));
        boolean seaAffinity =
            (mob.getType().is(SEA_DRAGONS) && target.getType().is(AQUATIC)) ||
            (mob.getType().is(AQUATIC) && target.getType().is(SEA_DRAGONS));
        boolean matches=protectedPlayer||!(target instanceof ServerPlayer)&&(forestAffinity||caveAffinity||seaAffinity);
        if(!matches)return false;
        return CreatureAffinityPolicy.suppress(true,CreatureAffinity.exempt(mob)||
            target instanceof Mob other&&CreatureAffinity.exempt(other),CreatureAffinity.provoked(mob,target));
    }

    private static void onTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        LivingEntity proposed = event.getNewAboutToBeSetTarget();
        if (!event.isCanceled() && proposed != null && shouldDropTarget(mob, proposed,false)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    /** Clear old targets selected before a player became a vampire or lich. */
    private static void onMobTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.tickCount % 10 != 0) return;
        CreatureFriendship.reconcile(mob);
        LivingEntity target = mob.getTarget();
        if (target != null && shouldDropTarget(mob, target,true)) mob.setTarget(null);
    }

    /** Complete non-vanilla living-mob census, emitted for each test server. */
    private static void onServerStarted(ServerStartedEvent event) {
        int total = 0, classified = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if ("minecraft".equals(id.getNamespace()) || type.getCategory() == MobCategory.MISC) continue;
            total++;
            String group = type.is(EntityTypeTags.UNDEAD) || type.is(EXTRA_UNDEAD) ? "undead"
                    : type.is(FAE) ? "fae"
                    : type.is(DEMONS) ? "demon"
                    : type.is(FOREST_DRAGONS) ? "forest_dragon"
                    : type.is(CAVE_DRAGONS) ? "cave_dragon"
                    : type.is(SEA_DRAGONS) ? "sea_dragon"
                    : type.is(AQUATIC) ? "aquatic"
                    : "unclassified";
            if (!"unclassified".equals(group)) classified++;
            TransformationsMod.LOGGER.info("TMM_MOB_CENSUS id={} category={} alliance={}",
                    id, type.getCategory(), group);
        }
        TransformationsMod.LOGGER.info(
                "TMM_MOB_CENSUS_SUMMARY modded_nonmisc={} classified={} unclassified={}",
                total, classified, total - classified);
    }
}
