package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Spawn helper returns true even if world insertion fails. Scope only the held rod callsite. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.rod.UnstableReservoirRodItem",remap=false)
public abstract class BotaniaReservoirObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/rod/UnstableReservoirRodItem;spawnMissile(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;DDD)Z"),require=0,remap=false)
    private boolean tyr$fire(Level level,LivingEntity caster,double x,double y,double z,Operation<Boolean> original,Level castLevel,LivingEntity user,ItemStack stack){
        if(!(caster instanceof Player player)||caster!=user||level!=castLevel)
            return original.call(level,caster,x,y,z);
        String id=BotaniaDirectActions.id(player,level,stack);
        return tyr$scope.around(player,()->original.call(level,caster,x,y,z),
            ()->{if("botania:missile_rod".equals(id))BotaniaDirectActions.completed(player,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="spawnMissile(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;DDD)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$spawn(Level level,Entity missile,Operation<Boolean> original,Level castLevel,LivingEntity caster){
        boolean accepted=original.call(level,missile);
        tyr$scope.accept(caster,accepted&&caster!=null&&level==castLevel&&caster.level()==level&&missile.level()==level);
        return accepted;
    }
}
