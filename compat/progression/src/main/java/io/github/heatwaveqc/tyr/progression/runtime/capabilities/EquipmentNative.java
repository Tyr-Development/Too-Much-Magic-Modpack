package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.EquipmentPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.util.List;

/** Native gear writes and mining context; only linked during execution. */
final class EquipmentNative {
    private EquipmentNative(){}
    static void durability(ServerPlayer p,int rank,EquipmentPolicy.Durability config){
        int amount=config.amount(p.tickCount,rank);
        if(amount<=0)return;
        for(var slot:slots(config.slot())){
            var stack=p.getItemBySlot(slot);
            if(!stack.isDamageableItem()||!Selectors.item(config.selector(),stack))continue;
            if(config.repair()){
                if(stack.isDamaged())stack.setDamageValue(config.repairedDamage(stack.getDamageValue(),amount));
            }else stack.hurtAndBreak(amount,p,slot);
        }
    }
    private static List<EquipmentSlot> slots(EquipmentPolicy.Slot slot){
        return switch(slot){
            case MAINHAND->List.of(EquipmentSlot.MAINHAND);
            case OFFHAND->List.of(EquipmentSlot.OFFHAND);
            case HEAD->List.of(EquipmentSlot.HEAD);
            case CHEST->List.of(EquipmentSlot.CHEST);
            case LEGS->List.of(EquipmentSlot.LEGS);
            case FEET->List.of(EquipmentSlot.FEET);
            case ARMOR->List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET);
            case ALL->List.of(EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET);
        };
    }
    static double mining(ServerPlayer p,PlayerEvent.BreakSpeed event,Definition.Effect effect,int rank,EquipmentPolicy.MiningSpeed c){
        return Selectors.block(c.selector(),event.getState())&&FormCombatContext.mining(p,event.getState(),effect)
            ?c.contribution(rank):0;
    }
    static boolean harvest(BlockState state,int required,int rank,EquipmentPolicy.HarvestTier c){
        return Selectors.block(c.selector(),state)&&c.permits(rank,required);
    }
}
