package io.github.heatwaveqc.tmm.economy.runtime.enchanting;

import dev.shadowsoffire.apothic_enchanting.table.RavenTableStats;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import org.zeith.improvableskills.api.PlayerSkillData;
import org.zeith.improvableskills.data.PlayerDataManager;
import org.zeith.improvableskills.init.AbilitiesIS;
import org.zeith.improvableskills.init.GuiHooksIS;
import org.zeith.improvableskills.utils.GuiManager;
import io.github.heatwaveqc.tmm.economy.runtime.enchanting.PortableEnchantingPolicy.Route;

/** Native skill ownership, server configuration and durable, one-item Raven upgrade. */
public final class PortableRavenMenus {
    private PortableRavenMenus() {}
    private static final String KEY = "tmm_economy:portable_raven", E = KEY + "_eterna",
        Q = KEY + "_quanta", A = KEY + "_arcana";
    private static final ResourceLocation ITEM = ResourceLocation.fromNamespaceAndPath("apothic_enchanting", "raven_enchanting_table");

    private static PlayerSkillData data(ServerPlayer owner) {
        if (owner == null || !owner.isAlive() || owner.isSpectator() || !PortableEnchantingCutover.ready()
            || !AbilitiesIS.ENCHANTING.registered()) return null;
        var data = PlayerDataManager.getDataFor(owner);
        return data != null && data.persistedData != null && data.hasAbility(AbilitiesIS.ENCHANTING) ? data : null;
    }

    // -1 means malformed/missing authority; never treat corruption as uninstalled.
    private static int installed(PlayerSkillData data) {
        if (data == null) return -1;
        if (!data.persistedData.contains(KEY)) return 0;
        if (!data.persistedData.contains(KEY, Tag.TAG_BYTE)) return -1;
        byte value = data.persistedData.getByte(KEY);
        return value == 0 || value == 1 ? value : -1;
    }
    public static Route route(ServerPlayer owner) {
        int state = installed(data(owner));
        return state < 0 ? Route.INVALID : PortableEnchantingPolicy.route(PortableEnchantingConfig.MODE.get(), state == 1);
    }
    public static boolean canInstall(ServerPlayer owner) {
        return installed(data(owner)) == 0 && PortableEnchantingPolicy.canInstall(PortableEnchantingConfig.MODE.get(), false);
    }
    public static boolean legacyAllowed(ServerPlayer owner) {
        return route(owner) == Route.NATIVE && VirtualShelfService.legacyReady(owner);
    }
    public static boolean openLegacy(ServerPlayer owner, boolean books) {
        if (route(owner) != Route.NATIVE || !VirtualShelfService.resumeLegacyBooks(owner)) return false;
        if (books) GuiManager.openGuiCallback(GuiHooksIS.ENCH_POWER_BOOK_IO, owner);
        else GuiManager.openGuiCallback(GuiHooksIS.ENCHANTMENT, owner, Component.translatable("container.enchant"));
        return true;
    }
    private static int readStat(PlayerSkillData data, String key) {
        if (!data.persistedData.contains(key, Tag.TAG_INT)) return 0;
        return Math.clamp(data.persistedData.getInt(key), 0, 100);
    }
    public static void saveStats(ServerPlayer owner, PortableRavenMenu menu) {
        var data = data(owner);
        if (route(owner) != Route.RAVEN || owner.containerMenu != menu || data == null) return;
        var stats = menu.getRavenStats();
        data.persistedData.putInt(E, stats.eterna());
        data.persistedData.putInt(Q, stats.quanta());
        data.persistedData.putInt(A, stats.arcana());
    }
    public static boolean openRaven(ServerPlayer owner) {
        var data = data(owner);
        if (route(owner) != Route.RAVEN || data == null) return false;
        // Also handles shelves deposited during a later VIRTUAL_SHELVES configuration.
        if (!VirtualShelfService.refundAndRetireForRaven(owner)) return VirtualShelfMenus.openSetup(owner);
        var stats = new RavenTableStats(readStat(data, E), readStat(data, Q), readStat(data, A));
        var pos = owner.blockPosition();
        return owner.openMenu(new SimpleMenuProvider(
            (id, inventory, player) -> new PortableRavenMenu(id, inventory, stats),
            Component.translatable("menu.tmm_economy.portable_raven")), buf -> {
                buf.writeBlockPos(pos);
                buf.writeInt(stats.eterna());
                buf.writeInt(stats.quanta());
                buf.writeInt(stats.arcana());
            }).isPresent();
    }
    public static boolean install(ServerPlayer owner, VirtualShelfMenu menu) {
        var data = data(owner);
        if (data == null || !canInstall(owner) || owner.containerMenu != menu || !menu.stillValid(owner)
            || !menu.getCarried().isEmpty()) return false;
        int source = -1;
        for (int i = 0; i < 36; i++) {
            var stack = owner.getInventory().getItem(i);
            if (!stack.isEmpty() && ITEM.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) { source = i; break; }
        }
        if (source < 0) {
            owner.displayClientMessage(Component.translatable("message.tmm_economy.raven_missing"), true);
            return false;
        }
        // Refund exact escrow and legacy books before the one irreversible item debit.
        // Preflight refuses insufficient inventory capacity and malformed escrow without mutation.
        if (!VirtualShelfService.refundAndRetireForRaven(owner)) {
            owner.displayClientMessage(Component.translatable("message.tmm_economy.raven_refund_space"), true);
            return false;
        }
        owner.getInventory().getItem(source).shrink(1);
        data.persistedData.putBoolean(KEY, true);
        owner.getInventory().setChanged();
        data.sync();
        menu.broadcastChanges();
        owner.displayClientMessage(Component.translatable("message.tmm_economy.raven_installed"), true);
        openRaven(owner);
        return true;
    }
}
