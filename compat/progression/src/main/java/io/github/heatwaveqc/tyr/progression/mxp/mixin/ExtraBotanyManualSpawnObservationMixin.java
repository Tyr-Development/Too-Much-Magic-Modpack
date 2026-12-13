package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;

/** All selected concrete use methods spawn actual magic; capture origin before any consumable shrinks. */
@Pseudo
@Mixin(targets={"velrondevs.extrabotany.common.item.equipment.tool.BottledPixieItem",
    "velrondevs.extrabotany.common.item.equipment.tool.BottledStarItem",
    "velrondevs.extrabotany.common.item.equipment.tool.PhotonShotgunItem",
    "velrondevs.extrabotany.common.item.equipment.tool.UuzFanItem",
    "velrondevs.extrabotany.common.item.relic.JudahOathItem",
    "velrondevs.extrabotany.common.item.brew.HolyWaterGrenadeItem",
    "velrondevs.extrabotany.common.item.ZadkielItem",
    "velrondevs.extrabotany.common.item.equipment.tool.FlamescionWeaponItem"},remap=false)
public abstract class ExtraBotanyManualSpawnObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",require=0,remap=false)
    private InteractionResultHolder<ItemStack> tyr$use(Level level,Player p,InteractionHand hand,Operation<InteractionResultHolder<ItemStack>> original){
        String id=BotaniaDirectActions.id(p,level,p.getItemInHand(hand));
        return tyr$scope.around(p,()->original.call(level,p,hand),
            ()->{if(id!=null&&id.startsWith("extrabotany:"))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$spawn(Level level,Entity entity,Operation<Boolean> original,Level castLevel,Player p){
        boolean accepted=original.call(level,entity);
        tyr$scope.accept(p,accepted&&level==castLevel&&p.level()==level&&entity.level()==level);
        return accepted;
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$serverSpawn(ServerLevel level,Entity entity,Operation<Boolean> original,Level castLevel,Player p){
        boolean accepted=original.call(level,entity);
        tyr$scope.accept(p,accepted&&level==castLevel&&p.level()==level&&entity.level()==level);
        return accepted;
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),require=0,remap=false)
    private boolean tyr$buff(Player recipient,MobEffectInstance effect,Operation<Boolean> original,Level level,Player p){
        boolean accepted=original.call(recipient,effect);
        tyr$scope.accept(p,accepted&&recipient==p&&p.level()==level);
        return accepted;
    }
}
