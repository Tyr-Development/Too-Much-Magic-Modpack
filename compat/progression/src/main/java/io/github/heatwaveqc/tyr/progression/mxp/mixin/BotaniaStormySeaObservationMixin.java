package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import java.util.List;

/** Native push returns true only when it actually invokes movement for at least one entity. */
@Pseudo
@Mixin(targets="velrondevs.botania.module.botaniaextras.item.StormySeaRodItem",remap=false)
public abstract class BotaniaStormySeaObservationMixin {
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lvelrondevs/botania/module/botaniaextras/item/StormySeaRodItem;push(DDDIDLjava/util/List;)Z"),require=0,remap=false)
    private boolean tyr$push(double x,double y,double z,int range,double velocity,List<Entity> targets,Operation<Boolean> original,Level level,LivingEntity user,ItemStack stack){
        boolean result=original.call(x,y,z,range,velocity,targets);
        if(result&&user instanceof Player p&&p.isUsingItem()&&p.getUseItem()==stack){
            String id=BotaniaDirectActions.id(p,level,stack);
            if("botania:stormy_sea_rod".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_RETURN);
        }
        return result;
    }
}
