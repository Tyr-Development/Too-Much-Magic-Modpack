package io.github.heatwaveqc.tmm.worldgen;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

/** Safe spawn module; same identity is used for isolated registry tests. */
@Mod("tmm_safe_spawn")
public final class SafeSpawnMod {
    public SafeSpawnMod(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER,SafeSpawnConfig.SPEC,"tmm-safe-spawn-server.toml");
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,SafeSpawnHandler::onCreateSpawn);
    }
}
