package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.AttributeProjectionPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.EquipmentPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class EquipmentCapabilities {
    private EquipmentCapabilities(){}
    public static final class Attribute implements EffectHandlers.Capability<AttributeProjectionPolicy.Config>{
        public AttributeProjectionPolicy.Config decode(Definition.Effect e){return AttributeProjectionPolicy.Config.decode(e);}
        public boolean supportsRankValues(){return true;}
        public EffectHandlers.Handler bind(AttributeProjectionPolicy.Config c){return new AttributeBound(c);}
    }
    private record AttributeBound(AttributeProjectionPolicy.Config config) implements EffectHandlers.Handler{
        @Override public AttributeProjectionPolicy.Contribution attributeContribution(String occurrence,int rank){return config.contribution(occurrence,rank);}
    }
    public static final class Durability implements EffectHandlers.Capability<EquipmentPolicy.Durability>{
        public EquipmentPolicy.Durability decode(Definition.Effect e){return EquipmentPolicy.Durability.decode(e);}
        public EffectHandlers.Handler bind(EquipmentPolicy.Durability c){return new DurabilityBound(c);}
    }
    private record DurabilityBound(EquipmentPolicy.Durability config) implements EffectHandlers.Handler{
        @Override public void tick(ServerPlayer p,Definition.Effect e,int rank){EquipmentNative.durability(p,rank,config);}
    }
    public static final class MiningSpeed implements EffectHandlers.Capability<EquipmentPolicy.MiningSpeed>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_MINING;}
        public EquipmentPolicy.MiningSpeed decode(Definition.Effect e){return EquipmentPolicy.MiningSpeed.decode(e);}
        public boolean supportsRankValues(){return true;}
        public EffectHandlers.Handler bind(EquipmentPolicy.MiningSpeed c){return new MiningBound(c);}
    }
    private record MiningBound(EquipmentPolicy.MiningSpeed config) implements EffectHandlers.Handler{
        @Override public double miningBonus(ServerPlayer p,PlayerEvent.BreakSpeed event,Definition.Effect e,int rank){
            return EquipmentNative.mining(p,event,e,rank,config);
        }
    }
    public static final class HarvestTier implements EffectHandlers.Capability<EquipmentPolicy.HarvestTier>{
        public EquipmentPolicy.HarvestTier decode(Definition.Effect e){return EquipmentPolicy.HarvestTier.decode(e);}
        public EffectHandlers.Handler bind(EquipmentPolicy.HarvestTier c){return new HarvestBound(c);}
    }
    private record HarvestBound(EquipmentPolicy.HarvestTier config) implements EffectHandlers.Handler{
        @Override public boolean grantsHarvest(ServerPlayer p,BlockState state,int required,int rank){return EquipmentNative.harvest(state,required,rank,config);}
    }
}
