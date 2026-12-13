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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ExtraBotanyRelicSkillScope;

/** These five actual attackEntity methods are only observed inside the player skill scope. */
@Pseudo
@Mixin(targets={"velrondevs.extrabotany.common.item.relic.FirstFractalItem",
    "velrondevs.extrabotany.common.item.relic.InfluxWaverItem",
    "velrondevs.extrabotany.common.item.relic.StarWrathItem",
    "velrondevs.extrabotany.common.item.relic.TrueShadowKatanaItem",
    "velrondevs.extrabotany.common.item.relic.TrueTerrabladeItem"},remap=false)
public abstract class ExtraBotanyRelicProjectileObservationMixin {
    @WrapOperation(method="attackEntity(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$projectile(Level level,Entity projectile,Operation<Boolean> original,LivingEntity actor){
        boolean accepted=original.call(level,projectile);
        ExtraBotanyRelicSkillScope.spawn(actor,level,projectile,accepted);
        return accepted;
    }
}
