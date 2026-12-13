package io.github.heatwaveqc.tmm.economy.runtime.enchanting;

import net.neoforged.neoforge.common.ModConfigSpec;
import io.github.heatwaveqc.tmm.economy.runtime.enchanting.PortableEnchantingPolicy.Mode;

public final class PortableEnchantingConfig {
    private PortableEnchantingConfig() {}
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Mode> MODE;
    static {
        var builder = new ModConfigSpec.Builder();
        MODE = builder.comment("RAVEN_ONLY: native portable enchanting until permanent Raven installation.",
            "VIRTUAL_SHELVES: existing 32-position portable system.",
            "BOTH: virtual shelves until permanent Raven installation.",
            "Existing installed upgrades are retained if the mode changes.")
            .defineEnum("portableEnchantingMode", Mode.RAVEN_ONLY);
        SPEC = builder.build();
    }
}
