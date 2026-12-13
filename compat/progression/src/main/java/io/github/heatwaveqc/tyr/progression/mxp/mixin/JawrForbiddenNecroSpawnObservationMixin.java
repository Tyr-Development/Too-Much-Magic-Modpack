package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.DirectMagicActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Player;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.ForbiddenSummonScope;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.feature.necromancy.NecroHandler",remap=false)
public abstract class JawrForbiddenNecroSpawnObservationMixin {
    @WrapOperation(method="summonNecroAroundPos(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$spawn(ServerLevel level,Entity summon,Operation<Boolean> original,ServerLevel castLevel,Player summoner){
        boolean added=original.call(level,summon);
        ForbiddenSummonScope.spawned(summoner,added&&level==castLevel&&level==summoner.level());
        return added;
    }
}
