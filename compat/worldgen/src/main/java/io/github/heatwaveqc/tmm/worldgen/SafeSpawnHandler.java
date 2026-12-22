package io.github.heatwaveqc.tmm.worldgen;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.event.level.LevelEvent;
import java.util.concurrent.atomic.AtomicInteger;

/** Initial Overworld spawn only. Does not modify existing worlds or gamerules. */
public final class SafeSpawnHandler {
    private static final Logger LOG=LogUtils.getLogger();
    private SafeSpawnHandler() {}

    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if(event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)
            || !level.dimension().equals(Level.OVERWORLD) || event.getSettings().isInitialized()
            || !SafeSpawnConfig.ENABLED.get()) return;
        var cache=level.getChunkSource();
        var generator=cache.getGenerator();
        // Flat and custom generators retain their native start rules.
        if(!(generator instanceof NoiseBasedChunkGenerator)) {
            LOG.info("TMM safe spawn: unsupported generator {}; leaving native spawn selection",generator.getClass().getName());
            return;
        }
        SafeSpawnSearch.Settings settings;
        try { settings=SafeSpawnConfig.settings(); }
        catch(IllegalArgumentException invalid) { fallback(invalid.getMessage()); return; }
        if(settings.exclusions().values().stream().noneMatch(r->r>0)) return;
        for(var entry:settings.exclusions().entrySet()) {
            if(entry.getValue()>0 && !level.registryAccess().registryOrThrow(Registries.BIOME)
                .containsKey(net.minecraft.resources.ResourceLocation.parse(entry.getKey()))) {
                fallback("unknown configured biome "+entry.getKey());
                return;
            }
        }
        var initial=cache.randomState().sampler().findSpawnPosition();
        var chunk=new ChunkPos(initial);
        var origin=new SafeSpawnSearch.Point(chunk.getMiddleBlockX(),chunk.getMiddleBlockZ());
        var tested=new AtomicInteger();
        BlockPos[] accepted={null};
        long start=System.nanoTime();
        SafeSpawnSearch.Result result;
        try {
            result=MinecraftBiomeOracle.find(level,origin,settings,SafeSpawnConfig.MAX_NOISE_SAMPLES.get(),
                SafeSpawnConfig.MAX_COLUMNS.get(),SafeSpawnConfig.OPTIMIZED_OCEANS.get(),
                p->insideBorder(level,event.getSettings(),p)
                    && generator.getBaseHeight(p.x(),p.z(),Heightmap.Types.WORLD_SURFACE_WG,
                        level,cache.randomState())>generator.getSeaLevel(),
                p->{
                    if(tested.incrementAndGet()>SafeSpawnConfig.MAX_TERRAIN.get())
                        throw new SafeSpawnSearch.OracleBudgetExceeded("terrain candidate limit");
                    BlockPos pos=validateLand(level,p);
                    if(pos==null || !insideBorder(level,event.getSettings(),p)) return false;
                    // Guard the actual generated starting biome as well as the noise scan.
                    var biome=level.getBiome(pos).unwrapKey();
                    if(biome.isEmpty() || settings.exclusions().getOrDefault(biome.get().location().toString(),0)>0) return false;
                    accepted[0]=pos;
                    return true;
                });
        } catch(SafeSpawnSearch.OracleBudgetExceeded e) {
            fallback(e.getMessage());
            return;
        }
        if(result.status()!=SafeSpawnSearch.Status.FOUND || accepted[0]==null
            || !result.position().orElseThrow().equals(new SafeSpawnSearch.Point(accepted[0].getX(),accepted[0].getZ()))) {
            fallback("search result="+result.status()+", tile probes="+result.probes());
            return;
        }
        BlockPos pos=accepted[0];
        // This event precedes vanilla's initial spawn selection and bonus chest.
        // Apply exactly the verified coordinates, then retain vanilla chest behavior.
        event.getSettings().setSpawn(pos,0.0F);
        event.setCanceled(true);
        if(level.getServer().getWorldData().worldGenOptions().generateBonusChest()) {
            level.registryAccess().registry(Registries.CONFIGURED_FEATURE)
                .flatMap(registry->registry.getHolder(MiscOverworldFeatures.BONUS_CHEST))
                .ifPresent(holder->holder.value().place(level,generator,level.getRandom(),pos));
        }
        LOG.info("TMM safe spawn selected {} from origin {}; seed preserved; probes={}, terrain checks={}, elapsedMs={}",
            pos,origin,result.probes(),tested.get(),(System.nanoTime()-start)/1000000);
        LOG.info("TMM safe spawn verification mode={}",MinecraftBiomeOracle.optimizedMode(level,settings,SafeSpawnConfig.OPTIMIZED_OCEANS.get())?"frozen-ocean water-surface":"full-height");
    }

    private static void fallback(String reason) {
        LOG.error("TMM safe spawn NOT CERTIFIED: {}. {}",reason,SafeSpawnConfig.STRICT.get()
            ?"Strict mode: aborting initial spawn.":"Leaving vanilla initial spawn selection in place.");
        if(SafeSpawnConfig.STRICT.get()) throw new IllegalStateException("TMM safe spawn: "+reason);
    }

    private static boolean insideBorder(ServerLevel level,ServerLevelData data,SafeSpawnSearch.Point p) {
        var saved=data.getWorldBorder();
        double half=saved.getSize()/2.0;
        return Math.abs(p.x()+0.5-saved.getCenterX())<half
            && Math.abs(p.z()+0.5-saved.getCenterZ())<half
            && level.getWorldBorder().isWithinBounds(new BlockPos(p.x(),0,p.z()));
    }

    /** Only called after the exclusion scan; generates at most the bounded candidate areas. */
    private static BlockPos validateLand(ServerLevel level,SafeSpawnSearch.Point p) {
        int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.x(),p.z());
        if(y<=level.getMinBuildHeight() || y+1>=level.getMaxBuildHeight()) return null;
        var feet=new BlockPos(p.x(),y,p.z());
        var below=feet.below();
        BlockState ground=level.getBlockState(below);
        if(!ground.isFaceSturdy(level,below,Direction.UP) || !ground.getFluidState().isEmpty()
            || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS)
            || ground.is(Blocks.CAMPFIRE) || ground.is(Blocks.SOUL_CAMPFIRE)
            || ground.is(Blocks.POWDER_SNOW) || ground.is(BlockTags.FIRE)) return null;
        if(!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) return null;
        return feet;
    }
}
