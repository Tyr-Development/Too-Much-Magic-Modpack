package io.github.heatwaveqc.tyr.utilities.worldgen;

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
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

/** No server. Load the actual trial providers and the Utilities-generated pack twice. */
public final class NativeTrialTest {
    @TempDir Path packs;
    private static final Set<String> INFINITY_BIOMES = Set.of("amethyst_caves","limestone_grotto","molten_caves","sulfide_caves","deeprock_caverns","frozen_caves");

    @Test void trial() throws Exception {
        var mods=ModList.get();
        for(String id:List.of("infinity_cave","mr_lithosphere","lithostitched","alexscaves","codxlib","vanillabackport","platform"))
            assertTrue(mods.isLoaded(id),id);
        assertFalse(mods.isLoaded("tectonic"));
        var pearl=Class.forName("com.blackgear.vanillabackport.common.api.modules.ender_pearl_persistance.EnderPearlLoaderModule");
        verifyTicketSwitch(pearl);
        Path config=FMLPaths.CONFIGDIR.get().resolve(InfinityRouterPack.CONFIG);
        Files.createDirectories(config.getParent());
        Files.copy(Path.of(System.getProperty("trial.contract")),config);
        try {
            for(int attempt=0;attempt<2;attempt++) verify();
        } finally { Files.delete(config); }
    }

    private void verifyTicketSwitch(Class<?> pearl) throws Exception {
        var place=pearl.getMethod("placeEnderPearlTicket",ServerLevel.class,ChunkPos.class);
        // A null level catches any attempt to touch the chunk source. The exact
        // provider's first instruction sequence calls level.getChunkSource().
        var chunk=new ChunkPos(3,7);
        var folder=Files.createTempDirectory(packs,"config");
        Files.writeString(folder.resolve("tyr-utilities-compatibility.toml"),
                "disableBackportPearlTickets = true\ninventoryBookFix = true\n");
        try {
            ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.COMMON,folder);
            assertTrue(CompatibilityConfig.inventoryBookFix());
            assertTrue(CompatibilityConfig.disableBackportPearlTickets());
            assertEquals(40L,place.invoke(null,null,chunk));
        } finally {
            ConfigTracker.INSTANCE.unloadConfigs(ModConfig.Type.COMMON);
        }
        assertFalse(CompatibilityConfig.disableBackportPearlTickets());
        var original=assertThrows(java.lang.reflect.InvocationTargetException.class,()->place.invoke(null,null,chunk));
        assertInstanceOf(NullPointerException.class,original.getCause());
        System.out.println("PEARL_SWITCH_PASS enabled returns 40 without chunk access, unloaded reaches provider");
    }

    private void verify() throws Exception {
        var repo=ServerPacksSource.createPackRepository(packs,new DirectoryValidator(p -> false));
        var selection=new DataPackConfig(List.of("vanilla","mod_data","infinity_cave"),List.of());
        var config=new WorldDataConfiguration(selection,WorldDataConfiguration.DEFAULT.enabledFeatures());
        var loaded=new WorldLoader.PackConfig(repo,config,false,true).createResourceManager();
        try(var resources=loaded.getSecond()) {
            for(String key:List.of("infinity_cave:worldgen/noise_settings/overworld.json",
                    "minecraft:dimension_type/overworld.json","tyr_utilities:worldgen/noise/infinity_temperature.json"))
                assertEquals(InfinityRouterPack.ID,resources.getResource(ResourceLocation.parse(key)).orElseThrow().sourcePackId(),key);
            var layers = RegistryLayer.createRegistryAccess();
            var worldgen = RegistryDataLoader.load(resources,layers.getAccessForLoading(RegistryLayer.WORLDGEN),DataPackRegistriesHooks.getDataPackRegistries());
            var worldgenLayers = layers.replaceFrom(RegistryLayer.WORLDGEN,worldgen);
            var dimensions = RegistryDataLoader.load(resources,worldgenLayers.getAccessForLoading(RegistryLayer.DIMENSIONS),RegistryDataLoader.DIMENSION_REGISTRIES);
            var access = worldgenLayers.replaceFrom(RegistryLayer.DIMENSIONS,dimensions).compositeAccess();
            var stem = access.lookupOrThrow(Registries.LEVEL_STEM).getOrThrow(LevelStem.OVERWORLD).value();
            assertEquals(-128,stem.type().value().minY());
            assertEquals(640,stem.type().value().height());
            var generator = assertInstanceOf(NoiseBasedChunkGenerator.class,stem.generator());
            assertEquals(net.minecraft.resources.ResourceKey.create(Registries.NOISE_SETTINGS,ResourceLocation.parse("infinity_cave:overworld")),generator.generatorSettings().unwrapKey().orElseThrow());
            var settings = generator.generatorSettings().value();
            assertEquals(-128,settings.noiseSettings().minY());
            assertEquals(640,settings.noiseSettings().height());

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


            var noise=access.lookupOrThrow(Registries.NOISE);
            for(long seed:new long[]{42,424242}) {
                var router=RandomState.create(settings,noise,seed).router();
                for(int y:new int[]{-120,-65,-64,-56,-48,64,320,511})
                    assertTrue(Double.isFinite(router.finalDensity().compute(new DensityFunction.SinglePointContext(37,y,-71))));
            }
            System.out.println("TMM_TRIAL_PASS native bounds, cave biomes, picker, density and pearl transformation");
        }
    }
}
