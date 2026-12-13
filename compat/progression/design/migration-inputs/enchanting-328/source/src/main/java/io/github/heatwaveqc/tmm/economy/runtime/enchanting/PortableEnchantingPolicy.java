package io.github.heatwaveqc.tmm.economy.runtime.enchanting;

/** No game classes: one server-side choice for every portable route. */
public final class PortableEnchantingPolicy {
    private PortableEnchantingPolicy() {}
    public enum Mode { RAVEN_ONLY, VIRTUAL_SHELVES, BOTH }
    public enum Route { NATIVE, VIRTUAL, RAVEN, INVALID }
    public static Route route(Mode mode, boolean installed) {
        if (mode == null) return Route.INVALID;
        return switch (mode) {
            case RAVEN_ONLY -> installed ? Route.RAVEN : Route.NATIVE;
            case VIRTUAL_SHELVES -> Route.VIRTUAL;
            case BOTH -> installed ? Route.RAVEN : Route.VIRTUAL;
        };
    }
    public static boolean canInstall(Mode mode, boolean installed) {
        return mode != null && mode != Mode.VIRTUAL_SHELVES && !installed;
    }
}
