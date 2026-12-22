package io.github.heatwaveqc.tmm.worldgen;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-world server config; read only when selecting a fresh world's spawn. */
public final class SafeSpawnConfig {
    private SafeSpawnConfig() {}
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED, OPTIMIZED_OCEANS, STRICT;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> EXCLUSIONS;
    public static final ModConfigSpec.IntValue SEARCH_RADIUS, CANDIDATE_STEP, MAX_COLUMNS, MAX_TERRAIN;
    public static final ModConfigSpec.LongValue MAX_TILE_PROBES, MAX_NOISE_SAMPLES;
    static {
        var b=new ModConfigSpec.Builder();
        ENABLED=b.comment("Apply only to newly initialized normal Overworlds.").define("enabled",true);
        EXCLUSIONS=b.comment("Biome ID=horizontal exclusion radius in blocks; zero disables that ID.",
            "Empty list disables the search; duplicate IDs are rejected.")
            .defineListAllowEmpty("exclusions",SafeSpawnPolicy.DEFAULT_EXCLUSIONS,()->"minecraft:frozen_ocean=1500",SafeSpawnPolicy::validEntry);
        SEARCH_RADIUS=b.defineInRange("searchRadius",10000,0,10000);
        CANDIDATE_STEP=b.defineInRange("candidateStep",256,16,10000);
        MAX_TILE_PROBES=b.defineInRange("maxTileProbes",8000000L,1L,20000000L);
        MAX_NOISE_SAMPLES=b.defineInRange("maxNoiseSamples",60000000L,1L,120000000L);
        MAX_COLUMNS=b.defineInRange("maxCachedColumns",700000,1,1500000);
        MAX_TERRAIN=b.defineInRange("maxTerrainCandidates",32,1,128);
        OPTIMIZED_OCEANS=b.comment("Use the tested sea-surface biome band only for the two frozen ocean IDs",
            "and compatible noise generators. Disable for conservative full-height checking.")
            .define("optimizedFrozenOceans",true);
        STRICT=b.comment("Provisional failure policy: false logs an explicit uncertified vanilla fallback;",
            "true aborts world creation if no verified spawn can be selected.").define("strict",false);
        SPEC=b.build();
    }
    public static SafeSpawnSearch.Settings settings() {
        return new SafeSpawnSearch.Settings(SafeSpawnPolicy.parse(EXCLUSIONS.get()),
            SEARCH_RADIUS.get(),CANDIDATE_STEP.get(),MAX_TILE_PROBES.get());
    }
}
