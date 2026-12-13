package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NeoDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

/** Exact relocation operations. Destination binding and refused movement are not spells. */
@Pseudo
@Mixin(targets="com.breakinblocks.neovitae.api.sigil.effects.TelepositionSigilEffect",remap=false)
public abstract class NeoTelepositionObservationMixin {
    @WrapOperation(method="useOnAir(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;teleportTo(DDD)V"),require=0,remap=false)
    private void tyr$local(Player actor,double x,double y,double z,Operation<Void> original){
        Level source=actor.level();
        Vec3 before=actor.position();
        original.call(actor,x,y,z);
        NeoDirectActions.accepted(actor,source,actor.level()==source&&!before.equals(actor.position())&&actor.position().distanceToSqr(x,y,z)<1e-6);
    }
    @WrapOperation(method="useOnAir(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z"),require=0,remap=false)
    private boolean tyr$cross(Player actor,ServerLevel destination,double x,double y,double z,Set<RelativeMovement> relatives,float yaw,float pitch,Operation<Boolean> original){
        boolean result=original.call(actor,destination,x,y,z,relatives,yaw,pitch);
        NeoDirectActions.accepted(actor,destination,result&&actor.level()==destination&&actor.position().distanceToSqr(x,y,z)<1e-6);
        return result;
    }
}
