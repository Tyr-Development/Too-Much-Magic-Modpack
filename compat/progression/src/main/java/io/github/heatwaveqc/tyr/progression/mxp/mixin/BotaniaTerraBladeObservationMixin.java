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

/** Spawned magical burst, not normal weapon damage or its repair. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.equipment.tool.terrasteel.TerraBladeItem",remap=false)
public abstract class BotaniaTerraBladeObservationMixin {
    @WrapOperation(method="trySpawnBurst(Lnet/minecraft/world/entity/player/Player;F)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$burst(Level level,Entity burst,Operation<Boolean> original,Player player){
        String id=BotaniaDirectActions.id(player,level,player.getMainHandItem());
        boolean accepted=original.call(level,burst);
        if(accepted&&burst.level()==level&&"botania:terra_sword".equals(id))
            BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
}
