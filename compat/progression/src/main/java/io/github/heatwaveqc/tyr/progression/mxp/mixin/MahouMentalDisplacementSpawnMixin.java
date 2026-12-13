package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouSpawnObservations;

@Pseudo
@Mixin(targets="stepsword.mahoutsukai.effects.displacement.MentalDisplacementSpellEffect",remap=false)
public abstract class MahouMentalDisplacementSpawnMixin {
    @WrapOperation(method="leaveBody(Lnet/minecraft/world/entity/player/Player;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$spawn(Level level,Entity entity,Operation<Boolean> original,Player player){
        boolean accepted=original.call(level,entity);
        MahouSpawnObservations.spawn(player,"mental_displacement",level,entity,accepted);
        return accepted;
    }
}
