package io.github.heatwaveqc.tmm.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import java.util.HashMap;
import java.util.Map;

/**
 * Audit-only probe for a loaded disposable Overworld with its real biome source
 * and RandomState (no block reads, chunk requests, or world modifications).
 * Compare raw quart columns covering the entire candidate exclusion disk,
 * including a conservative two-quart halo for biome zoom. Report each target
 * independently; even a zero-miss result is not proof for unsampled seeds
 * or actual generated surface biomes.
 */
public final class MinecraftBiomeBandAudit {
    private MinecraftBiomeBandAudit() {}
    private static final int RADIUS = 1500;
    private static final int FROZEN = 1;
    private static final int DEEP = 2;
    public record Counts(long fullColumns, long bandColumns, long missedColumns,
                         String firstMiss) {}
    public record Report(long seed, String generator, String biomeSource,
                         int centerX, int centerZ, int minQuart, int maxQuart,
                         int bandLow, int bandHigh, long columns,
                         long bandQueries, long extraFullQueries,
                         long bandNanos, long extraFullNanos,
                         Counts frozen, Counts deep) {}
    private static int mask(Holder<Biome> biome) {
        String id = biome.unwrapKey().orElseThrow(() ->
            new IllegalStateException("Unkeyed biome in audit")).location().toString();
        return switch(id) {
            case "minecraft:frozen_ocean" -> FROZEN;
            case "minecraft:deep_frozen_ocean" -> DEEP;
            default -> 0;
        };
    }
    private static final class Counter {
        long full, band, missed;
        String first = "";
        void add(int bit, int f, int b, int x, int z) {
            if ((f & bit) != 0) full++;
            if ((b & bit) != 0) band++;
            if ((f & bit) != 0 && (b & bit) == 0) {
                missed++;
                if (first.isEmpty()) first = x + "," + z;
            }
        }
        Counts counts() { return new Counts(full,band,missed,first); }
    }
    public static Report compare(ServerLevel level, int centerX, int centerZ) {
        var cache = level.getChunkSource();
        var generator = cache.getGenerator();
        var source = generator.getBiomeSource();
        var sampler = cache.randomState().sampler();
        int min = Math.floorDiv(level.getMinBuildHeight(),4);
        int max = Math.floorDiv(level.getMaxBuildHeight()-1,4);
        int water = generator.getSeaLevel()-1;
        int low = Math.clamp(Math.floorDiv(water-2,4),min,max);
        int high = Math.clamp(Math.floorDiv(water-2,4)+1,min,max);
        int expanded = RADIUS+8;
        int x0 = Math.floorDiv(centerX-expanded,4), x1 = Math.floorDiv(centerX+expanded,4);
        int z0 = Math.floorDiv(centerZ-expanded,4), z1 = Math.floorDiv(centerZ+expanded,4);
        Map<Holder<Biome>,Integer> masks = new HashMap<>();
        byte[] band = new byte[Math.multiplyExact(x1-x0+1,z1-z0+1)];
        final int width = z1-z0+1;
        long n=0,bq=0,fq=0;
        long start=System.nanoTime();
        for(int x=x0;x<=x1;x++) for(int z=z0;z<=z1;z++) {
            // Scan the complete padded square, stronger than the target disk.
            int bits=0;
            for(int y=low;y<=high;y++) {
                bits |= masks.computeIfAbsent(source.getNoiseBiome(x,y,z,sampler),
                    MinecraftBiomeBandAudit::mask);
                bq++;
            }
            band[(x-x0)*width+z-z0]=(byte)bits;
            n++;
        }
        long bandNanos=System.nanoTime()-start;
        Counter frozen=new Counter(),deep=new Counter();
        start=System.nanoTime();
        for(int x=x0;x<=x1;x++) for(int z=z0;z<=z1;z++) {
            int b=band[(x-x0)*width+z-z0], full=b;
            for(int y=min;y<=max;y++) {
                if(y>=low && y<=high) continue;
                full |= masks.computeIfAbsent(source.getNoiseBiome(x,y,z,sampler),
                    MinecraftBiomeBandAudit::mask);
                fq++;
            }
            frozen.add(FROZEN,full,b,x,z);
            deep.add(DEEP,full,b,x,z);
        }
        return new Report(level.getSeed(),generator.getClass().getName(),
            source.getClass().getName(),centerX,centerZ,min,max,low,high,n,bq,fq,
            bandNanos,System.nanoTime()-start,frozen.counts(),deep.counts());
    }
}
