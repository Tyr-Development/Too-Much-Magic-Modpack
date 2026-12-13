package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouThirdPassScope;
import java.util.UUID;
import java.util.HashSet;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Wrap the callback at registration, so batched network jobs retain the original cast world. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.mystic.CupOfHeavenSpellScroll",remap=false)
public abstract class MahouGrailObservationMixin {
    @WrapOperation(method="doSpell(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;Lnet/minecraft/world/item/ItemStack;Z)Z",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/tile/mystic/CupOfHeavenMahoujinTileEntity;buildNetwork(Ljava/util/UUID;Ljava/util/function/Consumer;)V"),require=0,remap=false)
    private void tyr$network(@Coerce Object tile,UUID owner,Consumer<HashSet<BlockPos>> callback,Operation<Void> original,Player caster){
        if(tile instanceof BlockEntity be&&be.getLevel()==caster.level()&&caster.getUUID().equals(owner)&&MahouDirectActions.eligible(caster))
            original.call(tile,owner,MahouThirdPassScope.grail(caster,caster.level(),callback));
        else original.call(tile,owner,callback);
    }
    @WrapOperation(method="lambda$doSpell$1(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/item/ItemStack;Ljava/util/HashSet;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),require=0,remap=false)
    private boolean tyr$effect(LivingEntity target,MobEffectInstance effect,Operation<Boolean> original,Player caster){
        boolean accepted=original.call(target,effect);
        MahouThirdPassScope.grailApplied(caster,accepted&&target.level()==caster.level());
        return accepted;
    }
}
