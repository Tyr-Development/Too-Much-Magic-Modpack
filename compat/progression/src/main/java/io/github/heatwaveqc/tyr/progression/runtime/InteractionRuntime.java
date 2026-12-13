package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.foundation.InteractionPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Native interaction preflight, shared charge settlement and one successful animal receipt. */
final class InteractionRuntime {
    private InteractionRuntime(){}
    static void useTick(ServerPlayer p,LivingEntityUseItemEvent.Tick event){
        var used=event.getItem();
        if(!(used.getItem() instanceof BowItem)&&!(used.getItem() instanceof CrossbowItem))return;
        var settlement=new InteractionPolicy.BowSettlement();
        EffectHandlers.dispatch(p,EffectHandlers.BOW_CHARGE,(h,e,r)->settlement.contribute(h.bowChargeBonus(used,r)));
        if(settlement.extraTicks(p.tickCount)>0)
            event.setDuration(settlement.duration(p.tickCount,event.getDuration()));
    }
    static boolean animalFriendship(ServerPlayer p,PlayerInteractEvent.EntityInteract event){
        if(event.getHand()!=InteractionHand.MAIN_HAND||!p.getMainHandItem().isEmpty()||
            !(event.getTarget() instanceof Animal animal))return false;
        var action=new InteractionPolicy.AnimalAction(animal.getTarget()==p,animal.canFallInLove());
        if(!action.eligible())return false;
        boolean[] matched={false};
        // First matching occurrence, not FIRST_PER_TYPE: an earlier selector can miss.
        EffectHandlers.dispatch(p,EffectHandlers.ANIMAL_INTERACTION,(h,e,r)->{
            if(!matched[0]&&h.animalInteractionMatches(animal))matched[0]=true;
        });
        if(!matched[0])return false;
        if(action.calm())animal.setTarget(null);
        if(action.breed())animal.setInLove(p);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        ProgressionApi.record(p,Selectors.entityAction("animal_petted_unique",animal));
        ProgressionApi.record(p,Selectors.entityAction("animal_petted",animal));
        return true;
    }
}
