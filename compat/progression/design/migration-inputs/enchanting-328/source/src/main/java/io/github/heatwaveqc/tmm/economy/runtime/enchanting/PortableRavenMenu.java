package io.github.heatwaveqc.tmm.economy.runtime.enchanting;

import dev.shadowsoffire.apothic_enchanting.payloads.StatsPayload;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableItemHandler;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import dev.shadowsoffire.apothic_enchanting.table.RavenEnchantmentMenu;
import dev.shadowsoffire.apothic_enchanting.table.RavenTableStats;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Native Raven menu, slider payload and screen. No fake table or adjacent shelf scan. */
public final class PortableRavenMenu extends RavenEnchantmentMenu {
    private final EnchantmentTableItemHandler fuel;
    private EnchantmentTableStats preview;
    private float previewCap = Float.NaN;
    private long previewReload = -1;

    public PortableRavenMenu(int id, Inventory inventory, RavenTableStats stats) {
        this(id, inventory, stats, new EnchantmentTableItemHandler());
    }
    private PortableRavenMenu(int id, Inventory inventory, RavenTableStats stats, EnchantmentTableItemHandler fuel) {
        super(id, inventory, ContainerLevelAccess.create(inventory.player.level(), inventory.player.blockPosition()),
            fuel, inventory.player.blockPosition(), stats);
        this.fuel = fuel;
    }
    @Override public boolean stillValid(Player clicker) {
        return clicker == player && clicker.isAlive() && !clicker.isSpectator()
            && clicker instanceof ServerPlayer owner
            && PortableRavenMenus.route(owner) == PortableEnchantingPolicy.Route.RAVEN;
    }
    private EnchantmentTableStats currentStats() {
        var r = getRavenStats();
        // Physical Raven without shelves: one clue, no ambient treasure/stability/blacklists.
        return new EnchantmentTableStats(r.eterna(), r.quanta(), r.arcana(), 1, Set.of(), false, false);
    }
    @Override public void gatherStats() {
        if (!(player instanceof ServerPlayer owner) || getRavenStats() == null) return;
        stats = currentStats();
        if (owner.containerMenu == this) PacketDistributor.sendToPlayer(owner, new StatsPayload(stats));
    }
    @Override public void setPlayerStats(int eterna, int quanta, int arcana) {
        if (!(player instanceof ServerPlayer owner) || owner.containerMenu != this || !stillValid(owner)) return;
        super.setPlayerStats(eterna, quanta, arcana);
        PortableRavenMenus.saveStats(owner, this);
    }
    @Override public void slotsChanged(Container changed) {
        if (!(player instanceof ServerPlayer owner) || getRavenStats() == null || slots.isEmpty()
            || changed != getSlot(0).container) return;
        super.slotsChanged(changed);
        preview = currentStats();
        previewCap = preview.eterna(owner);
        previewReload = VirtualEnchantingReloads.revision();
    }
    @Override public boolean clickMenuButton(Player clicker, int button) {
        if (!(clicker instanceof ServerPlayer owner) || owner.containerMenu != this || !stillValid(owner)
            || button < 0 || button >= 3) return false;
        var current = currentStats();
        if (!current.equals(preview) || Float.compare(current.eterna(owner), previewCap) != 0
            || previewReload != VirtualEnchantingReloads.revision()) {
            slotsChanged(getSlot(0).container);
            broadcastChanges();
            return false;
        }
        return super.clickMenuButton(clicker, button);
    }
    @Override public void removed(Player owner) {
        super.removed(owner);
        if (owner instanceof ServerPlayer && fuel != null) {
            ItemStack remaining = fuel.extractItem(0, Integer.MAX_VALUE, false);
            if (!remaining.isEmpty()) clearContainer(owner, new SimpleContainer(remaining));
        }
    }
}
