package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import org.spongepowered.asm.mixin.Unique;

/** The native mainhand swing-triggered star summon, one observation for its accepted stars. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.equipment.tool.StarcallerItem",remap=false)
public abstract class BotaniaStarcallerObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="summonFallingStar(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",require=0,remap=false)
    private void tyr$summon(ItemStack stack,Level level,Player player,Operation<Void> original){
        String id=BotaniaDirectActions.id(player,level,stack);
        tyr$scope.around(player,()->original.call(stack,level,player),
            ()->{if("botania:star_sword".equals(id))BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="summonFallingStar(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$star(Level level,Entity star,Operation<Boolean> original,ItemStack stack,Level castLevel,Player player){
        boolean accepted=original.call(level,star);
        tyr$scope.accept(player,accepted&&level==castLevel&&star.level()==level&&player.getMainHandItem()==stack);
        return accepted;
    }
}
