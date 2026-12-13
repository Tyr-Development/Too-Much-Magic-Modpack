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
import net.minecraft.world.entity.item.ItemEntity;

/** Only active delivery scopes can observe these common helpers. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.util.Utils",remap=false)
public abstract class MahouGiveOrDropObservationMixin {
    @WrapOperation(method="giveOrDrop(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;addItem(Lnet/minecraft/world/item/ItemStack;)Z"),require=0,remap=false)
    private static boolean tyr$insert(Player p,ItemStack stack,Operation<Boolean> original){
        boolean accepted=original.call(p,stack);
        MahouThirdPassScope.delivered(p,accepted);
        return accepted;
    }
    @WrapOperation(method="giveOrDrop(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;drop(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/item/ItemEntity;"),require=0,remap=false)
    private static ItemEntity tyr$drop(Player p,ItemStack stack,boolean random,Operation<ItemEntity> original){
        ItemEntity dropped=original.call(p,stack,random);
        boolean accepted=dropped!=null&&dropped.level()==p.level()&&p.level() instanceof net.minecraft.server.level.ServerLevel server&&server.getEntity(dropped.getId())==dropped;
        MahouThirdPassScope.delivered(p,accepted);
        return dropped;
    }
}
