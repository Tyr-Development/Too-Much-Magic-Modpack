package io.github.heatwaveqc.tmm.cavepicker;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.validation.DirectoryValidator;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

/** Independent deep-provider control and two tall combined candidates. No chunks/server. */
public final class NativeCaveCompositionControl {
    @TempDir Path packs;
    private static final String PACK = "tmm-tall-cave-router";
    private static final int[] XZ = {-4096,-1024,-128,0,128,1024,4096};
    private static final int[] DEEP_Y = {-128,-124,-120,-112,-96,-80,-65,-64};
    private static final int[] UPPER_Y = {-48,0,63,128,255,319,400,511};
    private static final Set<String> INFINITY_BIOMES = Set.of("amethyst_caves","limestone_grotto","molten_caves","sulfide_caves","deeprock_caverns","frozen_caves");

    @Test
    public void nativeCaveComposition() throws Exception {
        String mode = System.getProperty("tmm.terrainProvider");
        boolean alex = Boolean.getBoolean("tmm.withAlex"), streams = Boolean.getBoolean("tmm.withStreams");
        String label = mode + (alex ? "-alex" : "") + (streams ? "-streams" : "");
        boolean tectonic = mode.equals("tectonic-caves"), lithosphere = mode.equals("lithosphere-caves");
        boolean combined = tectonic || lithosphere;
        assertTrue(combined || mode.equals("infinity"), "unknown cave control");
        var mods = ModList.get();
        assertTrue(mods.isLoaded("infinity_cave"));
        assertEquals(tectonic,mods.isLoaded("tectonic"));
        assertEquals(lithosphere,mods.isLoaded("mr_lithosphere"));
        assertEquals(alex,mods.isLoaded("alexscaves"),"Alex isolation");
        assertEquals(alex,mods.isLoaded("codxlib"),"Alex dependency isolation");
        assertEquals(streams,mods.isLoaded("streamsreflowing"),"Streams isolation");
        if (tectonic) NativeTerrainProfileControl.configureTectonic("tectonic-amplified", -128);

        List<String> enabled = new ArrayList<>(List.of("vanilla","mod_data","infinity_cave"));
        if (tectonic) enabled.add("tectonic");
        if (combined) {
            Path source = Path.of(System.getProperty("tmm.tallCavePack"));
            try (var walk = Files.walk(source)) {
                for (var p : walk.toList()) {
                    var dest = packs.resolve(PACK).resolve(source.relativize(p));
                    if (Files.isDirectory(p)) Files.createDirectories(dest);
                    else Files.copy(p,dest);
                }
            }
            enabled.add("file/" + PACK);
        }
        var repo = ServerPacksSource.createPackRepository(packs,new DirectoryValidator(p->false));
        var config = new WorldDataConfiguration(new DataPackConfig(enabled,List.of()),WorldDataConfiguration.DEFAULT.enabledFeatures());
        var loaded = new WorldLoader.PackConfig(repo,config,false,true).createResourceManager();
        try (var resources = loaded.getSecond()) {
            if (!combined) {
                // Export only to the private runner workspace, never the report
                // artifact. These are the effective native 1.21.1 baseline resources.
                Path originals = Path.of(System.getProperty("tmm.deepResourceDir"));
                var entries = new TreeMap<ResourceLocation,net.minecraft.server.packs.resources.Resource>(
                    Comparator.comparing(ResourceLocation::toString));
                entries.putAll(resources.listResources("worldgen/density_function", id -> id.getNamespace().equals("minecraft") && id.getPath().endsWith(".json")));
                var temp = ResourceLocation.parse("minecraft:worldgen/noise/temperature.json");
                entries.put(temp, resources.getResource(temp).orElseThrow());
                for (var entry : entries.entrySet()) {
                    var target = originals.resolve("data").resolve(entry.getKey().getNamespace()).resolve(entry.getKey().getPath());
                    Files.createDirectories(target.getParent());
                    try (var input = entry.getValue().open()) {
                        Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                assertTrue(Files.isRegularFile(originals.resolve("data/minecraft/worldgen/density_function/overworld/depth.json")), "missing original vanilla depth");
                System.out.println("DEEP_BASELINE_RESOURCE_EXPORT entries=" + entries.size());
            }
            if (combined) {
                for (var key : List.of("infinity_cave:worldgen/noise_settings/overworld.json","minecraft:dimension_type/overworld.json")) {
                    assertEquals("file/"+PACK, resources.getResource(ResourceLocation.parse(key)).orElseThrow().sourcePackId(),key);
                }
            }
            var layers = RegistryLayer.createRegistryAccess();
            var worldgen = RegistryDataLoader.load(resources,layers.getAccessForLoading(RegistryLayer.WORLDGEN),DataPackRegistriesHooks.getDataPackRegistries());
            var worldgenLayers = layers.replaceFrom(RegistryLayer.WORLDGEN,worldgen);
            if (tectonic) NativeTerrainProfileControl.applyTectonicHeight(worldgenLayers.compositeAccess());
            var dimensions = RegistryDataLoader.load(resources,worldgenLayers.getAccessForLoading(RegistryLayer.DIMENSIONS),RegistryDataLoader.DIMENSION_REGISTRIES);
            var access = worldgenLayers.replaceFrom(RegistryLayer.DIMENSIONS,dimensions).compositeAccess();
            var stem = access.lookupOrThrow(Registries.LEVEL_STEM).getOrThrow(LevelStem.OVERWORLD).value();
            assertEquals(-128,stem.type().value().minY());
            assertEquals(combined?640:448,stem.type().value().height());
            var generator = assertInstanceOf(NoiseBasedChunkGenerator.class,stem.generator());
            assertEquals(NativeRouterControl.INFINITY,generator.generatorSettings().unwrapKey().orElseThrow());
            var settings = generator.generatorSettings().value();
            assertEquals(-128,settings.noiseSettings().minY());
            assertEquals(combined?640:384,settings.noiseSettings().height());

            // Check the actual constructed generator's fluid picker, not just the JSON.
            var field = NoiseBasedChunkGenerator.class.getDeclaredField("globalFluidPicker");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            var picker = ((Supplier<Aquifer.FluidPicker>) field.get(generator)).get();
            assertTrue(picker.computeFluid(0,-124,0).at(-124).is(Blocks.LAVA),"deep lava boundary");
            assertFalse(picker.computeFluid(0,-123,0).at(-123).is(Blocks.LAVA),"must not flood Infinity Cave");
            Set<String> actualBiomes = new TreeSet<>();
            for (var biome : generator.getBiomeSource().possibleBiomes()) {
                var id = biome.unwrapKey().orElseThrow().location();
                if (id.getNamespace().equals("infinity_cave")) actualBiomes.add(id.getPath());
            }
            assertTrue(actualBiomes.containsAll(INFINITY_BIOMES), "missing Infinity biome candidates: "+actualBiomes);

            var alexAudit = alex ? new NativeAlexBiomeAudit(access,generator.getBiomeSource()) : null;
            var csv = new StringBuilder("seed,x,y,z,field,value\n");
            var biomes = new StringBuilder("seed,x,y,z,biome\n");
            var noise = access.lookupOrThrow(Registries.NOISE);
            int deepCount = 0, upperCount = 0;
            for (long seed : new long[]{424242,42}) {
                var state = RandomState.create(settings,noise,seed);
                if (alexAudit != null) alexAudit.sample(seed,state);
                var router = state.router();
                var upper = combined ? RandomState.create(access.lookupOrThrow(Registries.NOISE_SETTINGS)
                    .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value(),noise,seed).router() : null;
                for (int x:XZ) for(int z:XZ) {
                    for (int y:DEEP_Y) {
                        var pos = new DensityFunction.SinglePointContext(x,y,z);
                        for (var component:NoiseRouter.class.getRecordComponents()) {
                            var density = (DensityFunction)component.getAccessor().invoke(router);
                            double value = density.compute(pos);
                            assertTrue(Double.isFinite(value),component.getName());
                            csv.append(seed).append(',').append(x).append(',').append(y).append(',').append(z).append(',')
                                .append(component.getName()).append(',').append(value).append('\n');
                            deepCount++;
                        }
                        var id = generator.getBiomeSource().getNoiseBiome(x/4,y/4,z/4,state.sampler()).unwrapKey().orElseThrow().location();
                        biomes.append(seed).append(',').append(x).append(',').append(y).append(',').append(z).append(',').append(id).append('\n');
                    }
                    if (combined) for (int y:UPPER_Y) {
                        var pos = new DensityFunction.SinglePointContext(x,y,z);
                        for (var component:NoiseRouter.class.getRecordComponents()) {
                            double a = ((DensityFunction)component.getAccessor().invoke(router)).compute(pos);
                            double u = ((DensityFunction)component.getAccessor().invoke(upper)).compute(pos);
                            assertTrue(Double.isFinite(a));
                            assertEquals(u,a,1e-8,"upper "+component.getName()+" @ "+x+","+y+","+z+" seed "+seed);
                            upperCount++;
                        }
                    }
                }
            }
            Path output=Path.of(System.getProperty("tmm.terrainProfileDir"));
            Files.createDirectories(output);
            Files.writeString(output.resolve("cave-density-"+label+".csv"),csv);
            Files.writeString(output.resolve("cave-biomes-"+label+".csv"),biomes);
            if (alexAudit != null) alexAudit.finish(output,label);
            System.out.println("NATIVE_CAVE_COMPOSITION "+label+" deep_samples="+deepCount+" upper_parity_samples="+upperCount+" biomes="+actualBiomes+" picker=PASS");
        }
    }
}
