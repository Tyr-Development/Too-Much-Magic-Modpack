package io.github.heatwaveqc.tmm.worldgen;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Chunk-free conservative biome oracle. A vanilla biome zoom selects from
 * the eight corners around floor((blockCoordinate - 2) / 4). For a full
 * horizontal tile this yields a 3 by 3 neighborhood of quart columns.
 * Inspect all stored vertical quart layers, so unknown surface height cannot
 * hide an excluded biome. This can reject additional safe surface locations.
 * The adapter must use the same noise resolver as actual new chunk creation.
 */
public final class NoiseColumnOracle implements SafeSpawnSearch.TileOracle {
    @FunctionalInterface public interface QuartRadius {
        /** Zero for allowed, negative for unknown, positive exclusion radius. */
        int sample(int quartX, int quartY, int quartZ);
    }

    private final QuartRadius source;
    private final int minQuart, maxQuart, preferredQuart, maxRadius, maxColumns;
    private final long maxSamples;
    private final Map<Long, Integer> columns = new HashMap<>();
    private final Map<Long, Integer> coarseColumns = new HashMap<>();
    private long samples;

    public NoiseColumnOracle(QuartRadius source, int minBuildY, int maxBuildYExclusive,
                             int preferredBlockY, int maxRadius, long maxSamples, int maxColumns) {
        this.source = Objects.requireNonNull(source);
        if (minBuildY >= maxBuildYExclusive || maxRadius < 0 || maxSamples < 1 ||
            maxColumns < 1 || (long)maxBuildYExclusive - minBuildY > 4096)
            throw new IllegalArgumentException("Invalid oracle bounds");
        minQuart = Math.floorDiv(minBuildY, 4);
        maxQuart = Math.floorDiv(maxBuildYExclusive - 1, 4);
        preferredQuart = Math.clamp(Math.floorDiv(preferredBlockY, 4), minQuart, maxQuart);
        this.maxRadius = maxRadius;
        this.maxSamples = maxSamples;
        this.maxColumns = maxColumns;
    }

    public long samples() { return samples; }
    public int cachedColumns() { return columns.size(); }

    @Override public int coarseExclusionRadius(int x, int z) {
        return neighborhood(x, z, true);
    }

    @Override public int exclusionRadius(int x, int z) {
        return neighborhood(x, z, false);
    }

    private int neighborhood(int x, int z, boolean coarse) {
        if (maxRadius == 0) return 0;
        int largest = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int radius = column(x + dx, z + dz, coarse);
            if (radius < 0) return -1;
            largest = Math.max(largest, radius);
            if (largest == maxRadius) return largest;
        }
        return largest;
    }

    private int column(int x, int z, boolean coarse) {
        long key = ((long)x << 32) | (z & 0xffffffffL);
        Integer complete = columns.get(key);
        if (complete != null) return complete;
        if (coarse) {
            Integer cached = coarseColumns.get(key);
            if (cached != null) return cached;
            // The optional coarse cache never grows beyond the same limit.
            int value = sample(x, preferredQuart, z);
            if (coarseColumns.size() < maxColumns) coarseColumns.put(key, value);
            return value;
        }
        if (columns.size() >= maxColumns)
            throw new SafeSpawnSearch.OracleBudgetExceeded("Biome column cache limit");
        Integer cached = coarseColumns.remove(key);
        int largest = cached != null ? cached : sample(x, preferredQuart, z);
        if (largest >= 0 && largest < maxRadius) {
            for (int y = minQuart; y <= maxQuart; y++) {
                if (y == preferredQuart) continue;
                int radius = sample(x, y, z);
                if (radius < 0) { largest = -1; break; }
                largest = Math.max(largest, radius);
                if (largest == maxRadius) break;
            }
        }
        columns.put(key, largest);
        return largest;
    }

    private int sample(int x, int y, int z) {
        if (samples >= maxSamples)
            throw new SafeSpawnSearch.OracleBudgetExceeded("Raw biome sample limit");
        samples++;
        int value = source.sample(x, y, z);
        return value < 0 || value > maxRadius ? -1 : value;
    }
}
