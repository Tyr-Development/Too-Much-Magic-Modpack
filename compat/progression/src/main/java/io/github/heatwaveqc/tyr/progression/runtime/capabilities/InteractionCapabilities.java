package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.InteractionPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;

public final class InteractionCapabilities {
    private InteractionCapabilities(){}
    public static final class FastHands implements EffectHandlers.Capability<InteractionPolicy.FastHands>{
        public InteractionPolicy.FastHands decode(Definition.Effect e){return InteractionPolicy.FastHands.decode(e);}
        public EffectHandlers.Handler bind(InteractionPolicy.FastHands c){return new FastBound(c);}
    }
    private record FastBound(InteractionPolicy.FastHands config) implements EffectHandlers.Handler{
        @Override public double bowChargeBonus(ItemStack used,int rank){return InteractionNative.charge(used,rank,config);}
    }
    public static final class AnimalFriendship implements EffectHandlers.Capability<InteractionPolicy.Friendship>{
        public InteractionPolicy.Friendship decode(Definition.Effect e){return InteractionPolicy.Friendship.decode(e);}
        public EffectHandlers.Handler bind(InteractionPolicy.Friendship c){return new FriendshipBound(c);}
    }
    private record FriendshipBound(InteractionPolicy.Friendship config) implements EffectHandlers.Handler{
        @Override public boolean animalInteractionMatches(Animal animal){return InteractionNative.matches(animal,config);}
    }
}
