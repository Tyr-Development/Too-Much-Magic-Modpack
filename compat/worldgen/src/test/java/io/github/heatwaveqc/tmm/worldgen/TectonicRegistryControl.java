package io.github.heatwaveqc.tmm.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import net.minecraft.world.level.validation.DirectoryValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Native, mod-loader-initialized data-pack registry comparison.
 * No MinecraftServer, world, chunks or block reads are created.
 * This observes the actual registry-load phase, not later server-only hooks.
 */
public final class TectonicRegistryControl {
    @TempDir Path packs;

    @Test
    public void sampleTectonicClimate() throws Exception {
        var tectonic = ModList.get().getModContainerById("tectonic").orElseThrow(
            () -> new AssertionError("Pinned Tectonic was not loaded"));
        var lithostitched = ModList.get().getModContainerById("lithostitched").orElseThrow(
            () -> new AssertionError("Pinned Lithostitched was not loaded"));
        String version = tectonic.getModInfo().getVersion().toString();
        String lith = lithostitched.getModInfo().getVersion().toString();
        if (!version.equals("3.0.28") || !lith.equals("1.8.1"))
            throw new AssertionError("Wrong loaded versions: "+version+" / "+lith);

        // Match NeoForge's initial world pack configuration; no external user packs.
        var repo = ServerPacksSource.createPackRepository(packs,new DirectoryValidator(p -> false));
        var loaded = new WorldLoader.PackConfig(repo,WorldDataConfiguration.DEFAULT,false,true)
            .createResourceManager();
        try(var resources = loaded.getSecond()) {
            var tectonicResources = resources.listResources("worldgen",
                id -> id.getNamespace().equals("tectonic"));
            if(tectonicResources.isEmpty())
                throw new AssertionError("Tectonic worldgen data missing; not a valid control");
            var settingsRes = resources.getResource(
                ResourceLocation.withDefaultNamespace("worldgen/noise_settings/overworld.json")).orElseThrow();
            String settings;
            try(var in=settingsRes.open()) { settings=new String(in.readAllBytes(),StandardCharsets.UTF_8); }
            String settingsHash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(settings.getBytes(StandardCharsets.UTF_8)));
            System.out.println("TECTONIC_REGISTRY_PROVENANCE tectonic="+version+" lithostitched="+lith+
                " enabled="+loaded.getFirst().dataPacks().getEnabled()+
                " tectonicResources="+tectonicResources.size()+" noiseSettingsPack="+settingsRes.sourcePackId()+
                " noiseSettingsSHA256="+settingsHash+" referencesTectonic="+settings.contains("tectonic:"));
            // Fail inconclusive if the data is only present but no Tectonic overworld override is visible.
            if (!settings.contains("tectonic:") && settingsRes.sourcePackId().equals("vanilla"))
                throw new AssertionError("No observable Tectonic noise settings override");
            var layers=RegistryLayer.createRegistryAccess();
            var worldgen=RegistryDataLoader.load(resources,layers.getAccessForLoading(RegistryLayer.WORLDGEN),
                DataPackRegistriesHooks.getDataPackRegistries());
            var registries=layers.replaceFrom(RegistryLayer.WORLDGEN,worldgen).compositeAccess();
            var preset=registries.lookupOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).value();
            var generator=preset.createWorldDimensions().overworld();
            if(!(generator instanceof NoiseBasedChunkGenerator noiseGenerator))
                throw new AssertionError("Unexpected generator "+generator.getClass());
            var noise=noiseGenerator.generatorSettings().value();
            System.out.println("TECTONIC_REGISTRY_GENERATOR generator="+generator.getClass().getName()+
                " biomeSource="+generator.getBiomeSource().getClass().getName()+
                " seaLevel="+noise.seaLevel()+" minY="+noise.noiseSettings().minY()+
                " height="+noise.noiseSettings().height());
            NativeVanillaBiomeControl.sample("NATIVE_TECTONIC_REGISTRY_CONTROL",generator.getBiomeSource(),
                noise,registries.lookupOrThrow(Registries.NOISE));
        }
    }
}
