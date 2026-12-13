package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import com.llamalad7.mixinextras.sugar.Local;

/** Native accessory selection and actual accepted mount creation + rider attachment. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.network.serverbound.MountSkillPacket",remap=false)
public abstract class ExtraBotanyMountObservationMixin {
    @WrapOperation(method="summon(Lnet/minecraft/world/entity/player/Player;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;startRiding(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$ride(Player p,Entity mount,Operation<Boolean> original,Player actor,@Local(ordinal=0) ItemStack accessory){
        Level level=p.level();String id=BotaniaDirectActions.id(p,level,accessory);
        boolean accepted=original.call(p,mount);
        if(accepted&&p==actor&&p.getVehicle()==mount&&mount.level()==level&&("extrabotany:motor_accessory".equals(id)||"extrabotany:cosmic_car_key_accessory".equals(id)))
            BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
