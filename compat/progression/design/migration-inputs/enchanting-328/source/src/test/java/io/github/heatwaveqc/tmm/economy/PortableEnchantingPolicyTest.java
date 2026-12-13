package io.github.heatwaveqc.tmm.economy;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.heatwaveqc.tmm.economy.runtime.enchanting.PortableEnchantingPolicy.*;

class PortableEnchantingPolicyTest {
    @Test void allModeAndInstallationCombinations() {
        assertEquals(Route.NATIVE, route(Mode.RAVEN_ONLY, false));
        assertEquals(Route.RAVEN, route(Mode.RAVEN_ONLY, true));
        assertEquals(Route.VIRTUAL, route(Mode.VIRTUAL_SHELVES, false));
        assertEquals(Route.VIRTUAL, route(Mode.VIRTUAL_SHELVES, true));
        assertEquals(Route.VIRTUAL, route(Mode.BOTH, false));
        assertEquals(Route.RAVEN, route(Mode.BOTH, true));
        for (Mode mode : Mode.values()) {
            assertFalse(canInstall(mode, true));
            assertEquals(mode != Mode.VIRTUAL_SHELVES, canInstall(mode, false));
        }
        assertEquals(Route.INVALID, route(null, false));
        assertFalse(canInstall(null, false));
    }
}
