package io.github.heatwaveqc.tyr.progression.runtime.curios;

import com.google.common.collect.HashMultimap;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.fml.ModList;
import java.util.List;
import io.github.heatwaveqc.tyr.progression.core.BaselinePaths;
import io.github.heatwaveqc.tyr.progression.core.ChannelEngine;
import io.github.heatwaveqc.tyr.progression.core.ProgressionMath;
import io.github.heatwaveqc.tyr.progression.core.Signal;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.state.ProgressionAttachments;

/** Player-owned capacity, recomputed from saved achievement and current declarative effects. */
public final class CurioSlotRuntime {
    public static final String EFFECT = "curio_slot_capacity";
    public static final String SPELLBOOK = "spellbook";
    public static final ResourceLocation FIRST_BOOK = ResourceLocation.fromNamespaceAndPath("tyr_progression", "first_spellbook");
    private CurioSlotRuntime() {}
    private static boolean acquired(ServerPlayer player) {
        var server = player.getServer();
        if (server == null) return false;
        var advancement = server.getAdvancements().get(FIRST_BOOK);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
    /** Re-project only the reviewed zero-reward milestone from the durable
     * vanilla advancement, including acquisition during Newbie. No replayed
     * activity signals, ordinary XP awards or arbitrary milestone completion. */
    private static void replayAcquisition(ServerPlayer player) {
        var snapshot = PathRegistry.snapshot();
        var core = snapshot.paths().get(BaselinePaths.CORE);
        var config = snapshot.economy().channels();
        var catalog = snapshot.economy().catalog();
        if (core == null || !config.paths().containsKey(core.id()) || !snapshot.access().eligible(player,core.id())) return;
        var ledger = player.getData(ProgressionAttachments.LEDGER.get());
        var track = ChannelEngine.view(ledger,core,config,catalog);
        if (!track.joined() || track.completed(FIRST_BOOK.toString())) return;
        var milestone = core.milestones().stream().filter(m -> m.id().equals(FIRST_BOOK.toString())).findFirst().orElse(null);
        if (milestone == null || milestone.xp() != 0 || milestone.points() != 0 || milestone.fixedRewardXp() != 0
            || !milestone.after().isEmpty() || !milestone.completionAliases().isEmpty() || milestone.criteria().size() != 1) return;
        var criterion = milestone.criteria().getFirst();
        var signal = new Signal("advancement", FIRST_BOOK.toString(), java.util.Set.of());
        if (criterion.count() != 1 || !signal.matches(criterion.event(),criterion.selector())) return;
        var collected = ProgressionMath.collectMilestoneCriteria(core,track,signal);
        if (collected.criterionCount(ProgressionMath.counterKey(milestone.id(),0)) < 1) return;
        var completed = ProgressionMath.completeMilestone(collected,milestone);
        var next = ChannelEngine.ownership(ledger,core,completed,config);
        player.setData(ProgressionAttachments.LEDGER.get(),next.withEconomy(next.economy().withAchievement(milestone.id()),catalog));
    }

    public static void reconcile(ServerPlayer player, List<EffectRuntime.Active> effects) {
        if (!ModList.get().isLoaded("curios")) return;
        var desired = HashMultimap.<String, AttributeModifier>create();
        int paidBooks = 0;
        for (var active : effects) {
            var effect = active.effect();
            if (!EFFECT.equals(effect.type())) continue;
            String slot = effect.params().getOrDefault("slot", "");
            if (!slot.matches("[a-z0-9_]{1,64}")) continue;
            int amount = (int) Math.clamp(effect.amountPerRank() * active.rank(), 0, 64);
            if (SPELLBOOK.equals(slot)) { paidBooks = Math.min(2, paidBooks + amount); continue; }
            if (amount > 0) desired.put(slot, modifier("effect/" + active.id(), amount));
        }
        if (ModList.get().isLoaded("irons_spellbooks")) {
            boolean first = acquired(player);
            if (first) replayAcquisition(player);
            int total = io.github.heatwaveqc.tyr.progression.foundation.CurioCapacityMath.spellbookCapacity(first, paidBooks);
            if (total > 0) desired.put(SPELLBOOK, modifier("spellbook", total));
        }
        CurioAccess.reconcile(player, desired);
    }
    private static AttributeModifier modifier(String path, int amount) {
        return new AttributeModifier(ResourceLocation.fromNamespaceAndPath("tyr_progression", "curio_capacity/" + path),
            amount, AttributeModifier.Operation.ADD_VALUE);
    }
}
