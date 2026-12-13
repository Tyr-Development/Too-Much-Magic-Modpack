package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Transient marker attached only to a successfully spawned native held spell entity. */
public interface MahouFallenDownChannel {
    void tyr$armFallenDown(Player player,ItemStack held);
}
