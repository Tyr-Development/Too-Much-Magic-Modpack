package io.github.heatwaveqc.tmm.cavepicker;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.validation.DirectoryValidator;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Matched density profiles, not generated heightmaps. Each invocation loads a
 * single exact provider in a fresh native test JVM with no audit repair mixins.
 * No server or chunk creation.
 */
public final class NativeTerrainProfileControl {
    @TempDir Path packs;
    private static final long[] SEEDS = {424242L, 42L};
    private static final int EXTENT = 4096, STRIDE = 512, VERTICAL_STEP = 8;
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(
        "minecraft", "worldgen/noise_settings/overworld.json");
    private static final ResourceKey<net.minecraft.world.level.dimension.DimensionType> DIMENSION =
        ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "overworld"));

    private record Profile(String name, String pack, int minY, int height, RegistryAccess registries) {}

    // The exact Tectonic 3.0.28 config holder resolves constants when the
    // density JSON is decoded. Configure it before loading the registries.
    // Reflection keeps Tectonic off the Lithosphere-only compile/runtime API.
    static void configureTectonic(String provider) throws Exception {
        configureTectonic(provider, -64);
    }

    static void configureTectonic(String provider, int minY) throws Exception {
        var holder = Class.forName("dev.worldgen.tectonic.Tectonic").getField("CONFIG").get(null);
        var state = holder.getClass().getMethod("getState").invoke(holder);
        var terrain = state.getClass().getField("globalTerrain").get(state);
        var type = terrain.getClass();
        int max = provider.equals("tectonic") ? 320 : 512;
        double scale = provider.equals("tectonic-amplified") ? 2.0 : 1.125;
        double boost = provider.equals("tectonic-amplified") ? 0.25 : 0.0;
        var height = Class.forName("dev.worldgen.tectonic.config.object.HeightLimits")
            .getConstructor(int.class, int.class).newInstance(minY, max);
        type.getField("heightLimits").set(terrain, height);
        type.getField("verticalScale").setDouble(terrain, scale);
        type.getField("elevationBoost").setDouble(terrain, boost);
        assertEquals(scale, type.getField("verticalScale").getDouble(terrain));
        assertEquals(boost, type.getField("elevationBoost").getDouble(terrain));
        System.out.printf(Locale.ROOT, "TECTONIC_PROFILE_CONFIG provider=%s min=%d max=%d scale=%.3f boost=%.3f%n",
            provider, minY, max, scale, boost);
    }

    // The native modifier is normally applied later in the server lifecycle.
    // Execute only that exact registered modifier here, not a fabricated
    // dimension override and not unrelated post-noise worldgen modifiers.
    static void applyTectonicHeight(RegistryAccess access) throws Exception {
        var manager = Class.forName("dev.worldgen.lithostitched.impl.worldgen.modifier.ModifierManager");
        var modifiers = (Map<?, ?>) manager.getMethod("getAllModifiers", RegistryAccess.class).invoke(null, access);
        var modifier = modifiers.get(ResourceLocation.fromNamespaceAndPath("tectonic", "set_height_limits"));
        assertNotNull(modifier, "exact native Tectonic height modifier absent");
        assertEquals("dev.worldgen.tectonic.lithostitched.SetHeightLimitsModifier", modifier.getClass().getName());
        modifier.getClass().getMethod("apply", RegistryAccess.class).invoke(modifier, access);
    }

    private record Point(int x, int z) {}
    private static Set<Point> coordinates() {
        Set<Point> result = new LinkedHashSet<>();
        // Preserve the A1 dense grid, add a coarse 65,536-block-wide grid.
        for (int x = -EXTENT; x <= EXTENT; x += STRIDE)
            for (int z = -EXTENT; z <= EXTENT; z += STRIDE) result.add(new Point(x,z));
        for (int x = -32768; x <= 32768; x += 4096)
            for (int z = -32768; z <= 32768; z += 4096) result.add(new Point(x,z));
        return result;
    }

    private Profile load(String provider) throws Exception {
        boolean tectonic = Set.of("tectonic", "tectonic-raised", "tectonic-amplified").contains(provider);
        assertTrue(tectonic || provider.equals("lithosphere"), "unknown provider");
        var mods = ModList.get();
        assertEquals(tectonic, mods.isLoaded("tectonic"), "Tectonic classpath isolation");
        assertEquals(!tectonic, mods.isLoaded("mr_lithosphere"), "Lithosphere classpath isolation");
        assertFalse(mods.isLoaded("infinity_cave"), "Infinity Cave must not be loaded");
        assertTrue(mods.isLoaded("lithostitched"), "native dependency required");

        String name = provider.equals("tectonic") || provider.equals("lithosphere") ? provider + "-default" : provider;
        int minY = -64, height = provider.equals("tectonic") ? 384 : 576;
        if (tectonic) configureTectonic(provider);
        var repo = ServerPacksSource.createPackRepository(packs, new DirectoryValidator(p -> false));
        var loaded = new WorldLoader.PackConfig(repo, WorldDataConfiguration.DEFAULT, false, true).createResourceManager();
        try (var resources = loaded.getSecond()) {
            var enabled = loaded.getFirst().dataPacks().getEnabled();
            assertFalse(enabled.contains("infinity_cave"), "unexpected Infinity Cave data");
            assertEquals(tectonic, enabled.contains("tectonic"), "Tectonic resource pack isolation");
            String source = resources.getResource(NOISE).orElseThrow().sourcePackId();
            if (tectonic) assertEquals("tectonic", source);
            else assertNotEquals("vanilla", source, "Lithosphere noise settings must not fall back to vanilla");
            var layers = RegistryLayer.createRegistryAccess();
            var worldgen = RegistryDataLoader.load(resources,
                layers.getAccessForLoading(RegistryLayer.WORLDGEN),
                DataPackRegistriesHooks.getDataPackRegistries());
            var access = layers.replaceFrom(RegistryLayer.WORLDGEN, worldgen).compositeAccess();
            if (tectonic && !provider.equals("tectonic")) applyTectonicHeight(access);
            var settings = access.lookupOrThrow(Registries.NOISE_SETTINGS)
                .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
            assertEquals(minY, settings.noiseSettings().minY(), name);
            assertEquals(height, settings.noiseSettings().height(), name);
            var dimension = access.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(DIMENSION).value();
            assertEquals(minY, dimension.minY(), name + " dimension minY");
            assertEquals(height, dimension.height(), name + " dimension height");
            System.out.println("TERRAIN_PROVIDER " + provider + " noise_pack=" + source + " enabled=" + enabled);
            return new Profile(name, source, minY, height, access);
        }
    }

    private static double sample(DensityFunction density, int x, int y, int z) {
        double value = density.compute(new DensityFunction.SinglePointContext(x, y, z));
        if (!Double.isFinite(value)) fail("Nonfinite density at " + x + "," + y + "," + z);
        return value;
    }

    // Coarse scan and local refinement. A narrow positive interval between coarse
    // samples can be missed, so this is explicitly a sampled solid-top proxy.
    private static int solidTop(NoiseRouter router, int x, int z, int minY, int maxY) {
        var density = router.finalDensity();
        for (int y = maxY; y >= minY; y -= VERTICAL_STEP) {
            if (sample(density, x, y, z) > 0) {
                for (int fine = Math.min(maxY, y + VERTICAL_STEP - 1); fine > y; fine--) {
                    if (sample(density, x, fine, z) > 0) return fine;
                }
                return y;
            }
        }
        if (sample(density, x, minY, z) > 0) return minY;
        return minY - 1;
    }

    private static void append(Profile profile, StringBuilder csv) {
        var access = profile.registries();
        var settings = access.lookupOrThrow(Registries.NOISE_SETTINGS)
            .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        int maxY = profile.minY() + profile.height() - 1;
        for (long seed : SEEDS) {
            var router = RandomState.create(settings, access.lookupOrThrow(Registries.NOISE), seed).router();
            int columns = 0, found = 0, min = maxY, max = profile.minY() - 1;
            long sum = 0;
            for (Point point : coordinates()) {
                    int x = point.x(), z = point.z();
                    int top = solidTop(router, x, z, profile.minY(), maxY);
                    if (top >= profile.minY()) {
                        found++; min = Math.min(min, top); max = Math.max(max, top); sum += top;
                    }
                    int negative = 0, samples = 0;
                    // Identical shared-depth sample domain for both providers.
                    for (int y = -56; y <= -8; y += VERTICAL_STEP) {
                        if (sample(router.finalDensity(), x, y, z) <= 0) negative++;
                        samples++;
                    }
                    csv.append(profile.name()).append(',').append(seed).append(',')
                        .append(x).append(',').append(z).append(',').append(top).append(',')
                        .append(negative).append(',').append(samples).append(',')
                        .append(sample(router.continents(), x, 63, z)).append(',')
                        .append(sample(router.erosion(), x, 63, z)).append(',')
                        .append(sample(router.depth(), x, 63, z)).append(',')
                        .append(sample(router.ridges(), x, 63, z)).append(',')
                        .append(sample(router.temperature(), x, 63, z)).append(',')
                        .append(sample(router.vegetation(), x, 63, z)).append('\n');
                    columns++;
            }
            assertEquals(coordinates().size(), columns);
            assertTrue(found > 0, profile.name() + " no sampled solid columns");
            System.out.printf(Locale.ROOT,
                "TERRAIN_PROFILE provider=%s seed=%d columns=%d solid=%d min=%d max=%d mean=%.2f noise_y=%d..%d%n",
                profile.name(), seed, columns, found, min, max, (double)sum / found, profile.minY(), maxY);
        }
    }

    @Test
    public void matchedProviderProfiles() throws Exception {
        String provider = System.getProperty("tmm.terrainProvider");
        var profile = load(provider);
        var csv = new StringBuilder("provider,seed,x,z,solid_top_proxy,nonpositive_density_samples,depth_samples,continents,erosion,depth,ridges,temperature,vegetation\n");
        append(profile, csv);
        Path output = Path.of(System.getProperty("tmm.terrainProfileDir"));
        Files.createDirectories(output);
        Files.writeString(output.resolve("terrain-profile-" + provider + ".csv"), csv);
    }
}
