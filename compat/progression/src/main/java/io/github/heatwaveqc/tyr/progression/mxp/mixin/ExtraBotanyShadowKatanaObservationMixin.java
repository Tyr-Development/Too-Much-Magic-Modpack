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
import net.minecraft.server.level.ServerLevel;

/** Manual left-click pixie helper has a separate spawn from passive night healing. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.equipment.tool.ShadowKatanaItem",remap=false)
public abstract class ExtraBotanyShadowKatanaObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapOperation(method="onLeftClick(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",at=@At(value="INVOKE",target="Lvelrondevs/extrabotany/common/item/equipment/tool/ShadowKatanaItem;spawnPixie(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;)V"),require=0,remap=false)
    private void tyr$cast(ServerLevel level,Player p,LivingEntity target,Operation<Void> original){
        String id=BotaniaDirectActions.id(p,level,p.getMainHandItem());
        tyr$scope.around(p,()->{original.call(level,p,target);return null;},
            ()->{if("extrabotany:shadow_katana".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="spawnPixie(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;)V",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$pixie(ServerLevel level,Entity pixie,Operation<Boolean> original,ServerLevel castLevel,Player actor){
        boolean accepted=original.call(level,pixie);
        tyr$scope.accept(actor,accepted&&level==castLevel&&actor.level()==level&&pixie.level()==level);
        return accepted;
    }
}
