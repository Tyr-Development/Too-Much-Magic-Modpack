package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Native matched, learned, charged Ent Twig spell invocation. Void return is not hit proof. */
@Pseudo
@Mixin(targets="dev.sterner.witchery.network.payload.c2s.SymbologyCastC2SPayload",remap=false)
public abstract class JawrSymbologyObservationMixin {
    @WrapOperation(method="handleOnServer(Lnet/neoforged/neoforge/network/handling/IPayloadContext;)V",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery/core/api/SymbologySpell;onUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;I)V"),require=0,remap=false)
    private void tyr$symbology(@Coerce Object spell,ServerLevel level,ServerPlayer player,Vec3 aim,int rank,Operation<Void> original){
        original.call(spell,level,player,aim,rank);
        DirectMagicActions.symbology(player,spell);
    }
}
