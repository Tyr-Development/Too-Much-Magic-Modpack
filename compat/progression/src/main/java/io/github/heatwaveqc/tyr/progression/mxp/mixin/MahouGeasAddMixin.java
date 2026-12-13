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
import java.util.HashSet;

/** Adding an actual Geas, not removing one or reporting a false success with no attachment. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.effects.secret.GeasEffect",remap=false)
public abstract class MahouGeasAddMixin {
    @WrapOperation(method="add(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;Ljava/lang/String;)Z",
        at=@At(value="INVOKE",target="Ljava/util/HashSet;add(Ljava/lang/Object;)Z"),require=0,remap=false)
    private static boolean tyr$added(HashSet<?> set,Object value,Operation<Boolean> original,Player player){
        boolean added=original.call(set,value);
        MahouSpawnObservations.geas(player,added);
        return added;
    }
}
