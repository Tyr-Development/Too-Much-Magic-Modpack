package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.runtime.ClothingApi;
import io.github.heatwaveqc.tyr.progression.runtime.ModeRuntime;
import io.github.heatwaveqc.tyr.progression.foundation.InventoryRestrictionPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.common.util.TriState;
import java.util.List;

final class InventoryNative {
    private InventoryNative(){}
    private static int emptyInventorySlot(ServerPlayer p){
        return InventoryRestrictionPolicy.firstFree(i->p.getInventory().getItem(i).isEmpty());
    }
    public static void pickup(ServerPlayer p, ItemEntityPickupEvent.Pre event) {
        ItemStack item = event.getItemEntity().getItem();
        if (item.isEmpty()) return;
        int capacity = 0;
        for (int i = 1; i < 36; i++) {
            ItemStack slot = p.getInventory().getItem(i);
            if (slot.isEmpty()) capacity += InventoryRestrictionPolicy.capacity(true,false,item.getMaxStackSize(),0);
            else if (ItemStack.isSameItemSameComponents(slot,item))
                capacity += InventoryRestrictionPolicy.capacity(false,true,slot.getMaxStackSize(),slot.getCount());
            if (capacity >= item.getCount()) return;
        }
        // Leave the original item entity untouched on the ground.
        event.setCanPickup(TriState.FALSE);
    }


    static void reservedTick(ServerPlayer p){
        if (!p.getInventory().getItem(0).isEmpty()) {
            int free = emptyInventorySlot(p);
            if (free >= 0) {
                ItemStack old = p.getInventory().getItem(0);
                p.getInventory().setItem(0,ItemStack.EMPTY);
                p.getInventory().setItem(free,old);
                p.getInventory().setChanged();
            } else if (p.tickCount % 100 == 0) {
                p.displayClientMessage(Component.literal("Reserved fist: clear an inventory slot to move the item safely"),true);
            }
        }
    }
    static void armorTick(ServerPlayer p){
        if (ModeRuntime.value(p,"armor").equals("on")) {
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS,EquipmentSlot.FEET)) {
                ItemStack worn = p.getItemBySlot(slot);
                if (worn.isEmpty() || ClothingApi.isNonProtective(worn)) continue;
                boolean bound = EnchantmentHelper.has(worn,EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
                if (bound) {
                    // Must remain equipped. Ordinary wear triggers Unbreaking/break handlers,
                    // and any Life Mending repair still runs under its own mechanics.
                    if (worn.isDamageableItem() && p.tickCount % 20 == 0)
                        worn.hurtAndBreak(1,p,slot);
                    continue;
                }
                int free = emptyInventorySlot(p);
                if (free >= 0) {
                    p.setItemSlot(slot,ItemStack.EMPTY);
                    p.getInventory().setItem(free,worn);
                    p.getInventory().setChanged();
                } else if (p.tickCount % 100 == 0) {
                    p.displayClientMessage(Component.literal("Armor Lock: inventory full; armor cannot be moved safely"),true);
                }
            }
        }

    }
}
