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
@Mixin(targets="stepsword.mahoutsukai.item.spells.displacement.MentalDisplacementSpellScroll",remap=false)
public abstract class MahouMentalDisplacementScopeMixin {
    @WrapOperation(method="doSpell(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;Lnet/minecraft/world/item/ItemStack;)Z",at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/effects/displacement/MentalDisplacementSpellEffect;leaveBody(Lnet/minecraft/world/entity/player/Player;)Z"),require=0,remap=false)
    private boolean tyr$invoke(Player player,Operation<Boolean> original){
        return MahouSpawnObservations.around(player,"mental_displacement",()->original.call(player));
    }
}
