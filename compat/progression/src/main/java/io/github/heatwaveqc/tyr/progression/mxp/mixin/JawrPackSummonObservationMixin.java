package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Unique;

/** Aggregate only successful native spawns in this exact pack invocation. */
@Pseudo
@Mixin(targets="dev.sterner.witchery.content.ability.PackSummonAbility",remap=false)
public abstract class JawrPackSummonObservationMixin {
    @Unique private static final NativeCompletionScope tyr$pack=new NativeCompletionScope();
    @WrapMethod(method="summon(Lnet/minecraft/world/entity/player/Player;)Z",require=0,remap=false)
    private boolean tyr$cast(Player player,Operation<Boolean> original){
        return tyr$pack.around(player,()->original.call(player),
            ()->DirectMagicActions.jawrEffect(player,"pack_summon",Evidence.NATIVE_EFFECT_ACCEPTED));
    }
    @WrapOperation(method="summon(Lnet/minecraft/world/entity/player/Player;)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$spawn(Level level,Entity wolf,Operation<Boolean> original,Player player){
        boolean added=original.call(level,wolf);
        tyr$pack.accept(player,added&&wolf instanceof Wolf w&&player.getUUID().equals(w.getOwnerUUID())&&level==player.level());
        return added;
    }
}
