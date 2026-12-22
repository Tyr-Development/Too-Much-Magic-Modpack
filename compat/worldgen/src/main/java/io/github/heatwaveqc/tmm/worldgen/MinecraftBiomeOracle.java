package io.github.heatwaveqc.tmm.worldgen;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/** Minecraft 1.21.1 Mojang-mapped adapter; no chunk or block access. */
public final class MinecraftBiomeOracle {
    private MinecraftBiomeOracle() {}

    /** Backward-compatible full-height entry point. */
    public static SafeSpawnSearch.Result find(ServerLevel level, SafeSpawnSearch.Point origin,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns,
            java.util.function.Predicate<SafeSpawnSearch.Point> cheapLand,
            java.util.function.Predicate<SafeSpawnSearch.Point> verifiedLand) {
        return find(level, origin, settings, maxSamples, maxColumns, false, cheapLand, verifiedLand);
    }

    public static boolean optimizedMode(ServerLevel level, SafeSpawnSearch.Settings settings,
                                         boolean requested) {
        var generator=level.getChunkSource().getGenerator();
        boolean compatible=generator instanceof NoiseBasedChunkGenerator
            && generator.getBiomeSource() instanceof MultiNoiseBiomeSource
            && generator.getSeaLevel()==63
            && level.getMinBuildHeight()==-64 && level.getMaxBuildHeight()==320;
        return SafeSpawnPolicy.useOceanBand(settings.exclusions(),requested,compatible);
    }

    public static SafeSpawnSearch.Result find(ServerLevel level, SafeSpawnSearch.Point origin,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns, boolean optimized,
            java.util.function.Predicate<SafeSpawnSearch.Point> cheapLand,
            java.util.function.Predicate<SafeSpawnSearch.Point> verifiedLand) {
        var oracle = optimizedMode(level,settings,optimized)
            ? createSeaSurfaceDiagnostic(level,settings,maxSamples,maxColumns)
            : create(level, settings, maxSamples, maxColumns);
        var locator = new MinecraftBiomeLocator(level, settings);
        return SafeSpawnSearch.find(origin, level.getSeed(), settings, oracle,
            cheapLand, verifiedLand, locator);
    }

    public static NoiseColumnOracle create(ServerLevel level, SafeSpawnSearch.Settings settings,
                                           long maxSamples, int maxColumns) {
        return createForHeightRange(level, settings, maxSamples, maxColumns,
            level.getMinBuildHeight(), level.getMaxBuildHeight());
    }

    /**
     * Effective biome at the water surface
     * (sea level - 1), allowing every vertical corner of biome zoom.
     * Restricted to approved ocean-only mode in find(); not a proof about other heights.
     */
    public static NoiseColumnOracle createSeaSurfaceDiagnostic(ServerLevel level,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns) {
        int waterY = level.getChunkSource().getGenerator().getSeaLevel() - 1;
        int minQuart = Math.floorDiv(level.getMinBuildHeight(), 4);
        int maxQuart = Math.floorDiv(level.getMaxBuildHeight()-1, 4);
        int low = Math.clamp(Math.floorDiv(waterY-2,4), minQuart, maxQuart);
        int high = Math.clamp(Math.floorDiv(waterY-2,4)+1, minQuart, maxQuart);
        return createForHeightRange(level, settings, maxSamples, maxColumns, low*4, (high+1)*4);
    }

    private static NoiseColumnOracle createForHeightRange(ServerLevel level,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns,
            int minY, int maxYExclusive) {
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        BiomeSource source = generator.getBiomeSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        Map<String, Integer> exclusions = settings.exclusions();
        int maxRadius = exclusions.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        // Cache holder-to-radius mapping to avoid allocating a registry ID string
        // for every climate sample. Direct/unkeyed biome holders are unknown.
        Map<Holder<Biome>, Integer> radii = new HashMap<>();
        return new NoiseColumnOracle(
            (x, y, z) -> radii.computeIfAbsent(source.getNoiseBiome(x, y, z, sampler),
                holder -> holder.unwrapKey().map(key ->
                    exclusions.getOrDefault(key.location().toString(), 0)).orElse(-1)),
            minY, maxYExclusive, generator.getSeaLevel(),
            maxRadius, maxSamples, maxColumns);
    }
}
