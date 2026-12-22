package io.github.heatwaveqc.tmm.worldgen;

import net.minecraft.world.level.levelgen.Aquifer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.validation.DirectoryValidator;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

/** Exact mod-loaded native registry and constructor test; no MinecraftServer or generated world. */
public final class NativePickerControl {
    @TempDir Path packs;
    @Test
    public void nativePickerOwnership() throws Exception {
        for (var entry : java.util.Map.of("infinity_cave","0.7","tectonic","3.0.28","lithostitched","1.8.1").entrySet()) {
            var version=ModList.get().getModContainerById(entry.getKey()).orElseThrow().getModInfo().getVersion().toString();
            assertEquals(entry.getValue(),version);
        }
        var repo=ServerPacksSource.createPackRepository(packs,new DirectoryValidator(p -> false));
        var loaded=new WorldLoader.PackConfig(repo,WorldDataConfiguration.DEFAULT,false,true).createResourceManager();
        try (var resources=loaded.getSecond()) {
            assertTrue(loaded.getFirst().dataPacks().getEnabled().contains("tectonic"));
            assertTrue(loaded.getFirst().dataPacks().getEnabled().contains("infinity_cave"));
            var layers=RegistryLayer.createRegistryAccess();
            var worldgen=RegistryDataLoader.load(resources,layers.getAccessForLoading(RegistryLayer.WORLDGEN),
                DataPackRegistriesHooks.getDataPackRegistries());
            var registries=layers.replaceFrom(RegistryLayer.WORLDGEN,worldgen).compositeAccess();
            var preset=registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value();
            var source=preset.createWorldDimensions().overworld().getBiomeSource();
            var noise=registries.lookupOrThrow(Registries.NOISE_SETTINGS);
            var infinity=noise.getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,
                ResourceLocation.fromNamespaceAndPath("infinity_cave","overworld")));
            var tectonic=noise.getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,
                ResourceLocation.withDefaultNamespace("overworld")));
            assertEquals(-128,infinity.value().noiseSettings().minY());
            assertEquals(-64,tectonic.value().noiseSettings().minY());
            var ic=new NoiseBasedChunkGenerator(source,infinity);
            var tc=new NoiseBasedChunkGenerator(source,tectonic);
            var field=NoiseBasedChunkGenerator.class.getDeclaredField("globalFluidPicker");
            field.setAccessible(true);
            var ip=(Aquifer.FluidPicker)((Supplier<?>)field.get(ic)).get();
            var tp=(Aquifer.FluidPicker)((Supplier<?>)field.get(tc)).get();
            assertTrue(ip.computeFluid(0,-124,0).at(-124).is(Blocks.LAVA),"Infinity bottom lava must remain");
            assertFalse(ip.computeFluid(0,-123,0).at(-123).is(Blocks.LAVA),"Infinity cutoff must be -123");
            assertFalse(ip.computeFluid(0,-100,0).at(-100).is(Blocks.LAVA),"Infinity extended caves must not use Tectonic global lava");
            assertTrue(tp.computeFluid(0,-55,0).at(-55).is(Blocks.LAVA),"Tectonic native picker must remain unchanged");
            assertFalse(tp.computeFluid(0,-54,0).at(-54).is(Blocks.LAVA),"Tectonic cutoff must remain -54");
            System.out.println("NATIVE_PICKER_CONTROL PASS infinity=-123 tectonic=-54 exact registry holders; no server boot");
        }
    }
}
