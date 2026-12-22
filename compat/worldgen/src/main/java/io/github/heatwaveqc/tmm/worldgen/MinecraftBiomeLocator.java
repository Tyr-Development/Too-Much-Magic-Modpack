package io.github.heatwaveqc.tmm.worldgen;

import java.util.Map;
import java.util.TreeMap;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * Nature's Compass-style horizontal lookup through the vanilla biome source.
 * Only a positive in-radius hit can reject a candidate; a miss is never proof
 * of absence. The locator is optional and separately bounded.
 */
public final class MinecraftBiomeLocator implements SafeSpawnSearch.CandidateLocator {
    private static final int QUART_INCREMENT = 16; // 64 blocks
    private static final int MAX_CALLS = 64;
    private static final int MAX_LOCATOR_RADIUS = 2000;
    private final ServerLevel level;
    private final Map<Integer, Set<String>> byRadius = new TreeMap<>();
    private int calls;

    public MinecraftBiomeLocator(ServerLevel level, SafeSpawnSearch.Settings settings) {
        this.level = level;
        settings.exclusions().forEach((id,radius) -> {
            if (radius > 0) byRadius.computeIfAbsent(radius, ignored -> new HashSet<>()).add(id);
        });
    }

    public int calls() { return calls; }

    @Override public boolean hasNearbyExcludedBiome(SafeSpawnSearch.Point candidate) {
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        var source = generator.getBiomeSource();
        var sampler = chunks.randomState().sampler();
        int y = generator.getSeaLevel() - 1;
        for (var group : byRadius.entrySet()) {
            if (calls >= MAX_CALLS) return false; // fall back to dense verifier
            calls++;
            int radius = group.getKey();
            var hit = source.findBiomeHorizontal(candidate.x(), y, candidate.z(),
                Math.min(radius, MAX_LOCATOR_RADIUS), QUART_INCREMENT,
                holder -> holder.unwrapKey().map(key ->
                    group.getValue().contains(key.location().toString())).orElse(false),
                RandomSource.create(level.getSeed()), true, sampler);
            if (hit != null) {
                var pos = hit.getFirst();
                long dx = (long)pos.getX() - candidate.x();
                long dz = (long)pos.getZ() - candidate.z();
                // Native lookup is square/grid-based; respect the configured disk.
                if (dx*dx + dz*dz <= (long)radius*radius) return true;
            }
        }
        return false;
    }
}
