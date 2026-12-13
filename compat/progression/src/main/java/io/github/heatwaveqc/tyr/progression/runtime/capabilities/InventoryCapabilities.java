package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** Configuration-bound inventory restrictions and treasure selector query. */
public final class InventoryCapabilities {
    private InventoryCapabilities(){}
    public enum Enabled {INSTANCE}
    public static final class ReservedFist implements EffectHandlers.Capability<Enabled>{
        public Enabled decode(Definition.Effect e){return Enabled.INSTANCE;}
        public EffectHandlers.Handler bind(Enabled e){return new ReservedBound();}
    }
    private static final class ReservedBound implements EffectHandlers.Handler{
        @Override public void tick(ServerPlayer p,Definition.Effect e,int rank){InventoryNative.reservedTick(p);}
        @Override public void pickup(ServerPlayer p,ItemEntityPickupEvent.Pre event){InventoryNative.pickup(p,event);}
    }
    public static final class ArmorLock implements EffectHandlers.Capability<Enabled>{
        public Enabled decode(Definition.Effect e){return Enabled.INSTANCE;}
        public EffectHandlers.Handler bind(Enabled e){return new ArmorBound();}
    }
    private static final class ArmorBound implements EffectHandlers.Handler{
        @Override public void tick(ServerPlayer p,Definition.Effect e,int rank){InventoryNative.armorTick(p);}
    }
    public static final class TreasureHand implements EffectHandlers.Capability<String>{
        public String decode(Definition.Effect e){return e.selector();}
        public EffectHandlers.Handler bind(String selector){return new TreasureBound(selector);}
    }
    private record TreasureBound(String selector) implements EffectHandlers.Handler{
        @Override public boolean matchesBlock(BlockState state){return Selectors.block(selector,state);}
    }
}
