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
import net.minecraft.world.phys.Vec3;

/** Actual same-world arrival; no rejected destination or binding/setup. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.equipment.tool.RodOfDiscordItem",remap=false)
public abstract class ExtraBotanyDiscordObservationMixin {
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;teleportTo(DDD)V"),require=0,remap=false)
    private void tyr$move(Player target,double x,double y,double z,Operation<Void> original,Level level,Player p,InteractionHand hand){
        String id=BotaniaDirectActions.id(p,level,p.getItemInHand(hand));Vec3 before=target.position();
        original.call(target,x,y,z);
        if(target==p&&target.level()==level&&!before.equals(p.position())&&p.position().distanceToSqr(x,y,z)<1e-6&&"extrabotany:rod_of_discord".equals(id))
            BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
    }
}
