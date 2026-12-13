package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.FeyWitchActionPolicy;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.FeyWitchDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import net.minecraft.world.item.context.UseOnContext;

/** Only successful native scroll summons, not natural spawns, AI, altar recipes, or item consumption. */
@Pseudo
@Mixin(targets={"com.saphienyako.feywild.item.SummoningScrollItem","com.saphienyako.feywild.item.BossSummoningScrollItem"},remap=false)
public abstract class FeySummoningObservationMixin {
    @WrapOperation(method="useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$summon(Level level,Entity entity,Operation<Boolean> original,UseOnContext context){
        Player p=context.getPlayer();
        String id=FeyWitchDirectActions.id(p,level,context.getItemInHand(),"feywild");
        boolean accepted=original.call(level,entity);
        if(id!=null&&p!=null&&context.getLevel()==level&&entity.level()==level&&level instanceof ServerLevel server){
            boolean live=entity.isAlive()&&server.getEntity(entity.getId())==entity;
            boolean owned=p.getUUID().equals(MxpReflect.call(entity,"getOwner"));
            if(FeyWitchActionPolicy.summon(id,accepted,live,owned))
                FeyWitchDirectActions.completed(p,level,"feywild",id);
        }
        return accepted;
    }
}
