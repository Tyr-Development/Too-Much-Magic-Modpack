package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NeoDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.server.level.ServerLevel;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;

/** Accepted owned summon, not a boolean true after refused spawning. Dismissal is not a new summon. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.api.sigil.effects.NecromancySigilEffect",remap=false)
public abstract class NeoNecromancySigilObservationMixin {
    @WrapOperation(method="useOnAir(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$summon(ServerLevel level,Entity entity,Operation<Boolean> original,Level castLevel,Player actor){
        boolean accepted=original.call(level,entity);
        NeoDirectActions.accepted(actor,level,accepted&&level==castLevel&&entity.level()==level&&actor.getUUID().equals(MxpReflect.call(entity,"getOwnerUUID")));
        return accepted;
    }
}
