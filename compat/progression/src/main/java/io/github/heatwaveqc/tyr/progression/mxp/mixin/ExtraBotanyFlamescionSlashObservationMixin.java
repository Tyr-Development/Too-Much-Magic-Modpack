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

/** Multiple strengthened slashes form one action; no ordinary sword damage. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.equipment.tool.FlamescionWeaponItem",remap=false)
public abstract class ExtraBotanyFlamescionSlashObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="onLeftClick(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",require=0,remap=false)
    private void tyr$slash(Player p,Entity target,Operation<Void> original){
        Level level=p.level();String id=BotaniaDirectActions.id(p,level,p.getMainHandItem());
        tyr$scope.around(p,()->{original.call(p,target);return null;},
            ()->{if("extrabotany:flamescion_weapon".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="onLeftClick(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$spawn(Level level,Entity projectile,Operation<Boolean> original,Player p){
        boolean accepted=original.call(level,projectile);
        tyr$scope.accept(p,accepted&&p.level()==level&&projectile.level()==level);
        return accepted;
    }
}
