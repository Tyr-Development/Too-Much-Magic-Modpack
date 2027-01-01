package io.github.heatwaveqc.tmm.cavepicker;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.RandomState;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Invoke the provider's actual biome injection with explicit offline world context. */
final class NativeAlexBiomeAudit {
    private static final String ROOT="com.github.alexmodguy.alexscaves.";
    private static final Set<String> EXPECTED=Set.of("magnetic_caves","primordial_caves","toxic_caves","abyssal_chasm","forlorn_hollows","candy_cavity");
    private final BiomeSource source;
    private final Class<?> accessor;
    private final Method rare;
    private final Set<String> seen=new TreeSet<>();
    private final StringBuilder csv=new StringBuilder("seed,x,y,z,biome\n");
    private int eligible, sampled;

    NativeAlexBiomeAudit(RegistryAccess access,BiomeSource source) throws Exception {
        this.source=source;
        // Native config lifecycle normally runs during loading; reload the actual
        // per-biome provider conditions, with its untouched defaults in this JVM.
        var config=Class.forName(ROOT+"server.config.BiomeGenerationConfig");
        config.getMethod("reloadConfig").invoke(null);
        var rarity=Class.forName(ROOT+"server.level.biome.ACBiomeRarity");
        rarity.getMethod("init").invoke(null);
        rare=rarity.getMethod("getRareBiomeInfoForQuad",long.class,int.class,int.class);
        accessor=Class.forName(ROOT+"server.level.biome.MultiNoiseBiomeSourceAccessor");
        var biomeAccessor=Class.forName(ROOT+"server.level.biome.BiomeSourceAccessor");
        assertTrue(accessor.isInstance(source),"Alex's native MultiNoiseBiomeSource mixin missing");
        assertTrue(biomeAccessor.isInstance(source),"Alex's native biome map mixin missing");
        Map<ResourceKey<Biome>,Holder<Biome>> map=new HashMap<>();
        Set<Holder<Biome>> holders=new HashSet<>();
        var registry=access.lookupOrThrow(Registries.BIOME);
        for(String name:EXPECTED) {
            var key=ResourceKey.create(Registries.BIOME,ResourceLocation.fromNamespaceAndPath("alexscaves",name));
            var holder=registry.getOrThrow(key);
            map.put(key,holder);
            holders.add(holder);
        }
        biomeAccessor.getMethod("setResourceKeyMap",Map.class).invoke(source,map);
        biomeAccessor.getMethod("expandBiomesWith",Set.class).invoke(source,holders);
        assertTrue(source.possibleBiomes().containsAll(holders),"Alex biome source candidates incomplete");
        accessor.getMethod("setLastSampledDimension",ResourceKey.class).invoke(source,Level.OVERWORLD);
        assertEquals(Level.OVERWORLD,accessor.getMethod("getLastSampledDimension").invoke(source));
    }

    void sample(long seed,RandomState state) throws Exception {
        accessor.getMethod("setLastSampledSeed",long.class).invoke(source,seed);
        assertEquals(seed,accessor.getMethod("getLastSampledSeed").invoke(source));
        // Broad matched grid; prefilter with Alex's own rarity function, then
        // call actual injected biome selection at multiple depths and heights.
        for(int x=-32768;x<=32768;x+=256) for(int z=-32768;z<=32768;z+=256) {
            if(rare.invoke(null,seed,x/4,z/4)==null) continue;
            eligible++;
            for(int y=-120;y<=192;y+=24) {
                var key=source.getNoiseBiome(x/4,y/4,z/4,state.sampler()).unwrapKey().orElseThrow().location();
                sampled++;
                if(key.getNamespace().equals("alexscaves")) {
                    seen.add(key.getPath());
                    csv.append(seed).append(',').append(x).append(',').append(y).append(',').append(z).append(',').append(key).append('\n');
                }
            }
        }
    }

    void finish(Path output,String mode) throws Exception {
        Files.writeString(output.resolve("alex-biomes-"+mode+".csv"),csv);
        System.out.println("ALEX_NATIVE_SELECTION "+mode+" eligible_columns="+eligible+" sampled="+sampled+" selected="+seen);
        assertTrue(eligible>0,"Alex rarity sampling did not execute");
        assertEquals(EXPECTED,seen,"not all native Alex cave biomes selected in bounded sample");
    }
}
