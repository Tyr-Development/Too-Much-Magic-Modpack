package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.InteractionPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;

final class InteractionNative {
    private InteractionNative(){}
    static double charge(ItemStack used,int rank,InteractionPolicy.FastHands c){
        return Selectors.item(c.weapon(),used)?c.contribution(rank):0;
    }
    static boolean matches(Animal animal,InteractionPolicy.Friendship c){
        return Selectors.entity(c.selector(),animal);
    }
}
