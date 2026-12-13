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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ExtraBotanyArchiveIdentity;

/** Native copied burst has its own dedup, never label it as the actual Excalibur item. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.relic.void_archives.variants.Excalibur",remap=false)
public abstract class ExtraBotanyArchiveExcaliburObservationMixin {
    @WrapOperation(method="trySpawnBurst(Lnet/minecraft/world/entity/player/Player;F)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$burst(Level level,Entity projectile,Operation<Boolean> original,Player p){
        boolean selected=ExtraBotanyArchiveIdentity.selected(p,level,p.getMainHandItem(),"excalibur");
        boolean accepted=original.call(level,projectile);
        if(selected&&accepted&&projectile.level()==level)BotaniaDirectActions.completed(p,level,"extrabotany:void_archives",Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
