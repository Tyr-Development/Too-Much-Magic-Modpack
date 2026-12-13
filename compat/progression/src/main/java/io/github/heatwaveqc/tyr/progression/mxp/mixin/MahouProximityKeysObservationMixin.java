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
import net.minecraft.resources.ResourceLocation;

/** Actual teleport request on hit, not normal melee/mining use. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.projection.ProximityProjection.ProximityProjectionKeys",remap=false)
public abstract class MahouProximityKeysObservationMixin {
    @WrapOperation(method="hurtEnemy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/util/MahouTsukaiTeleporter;teleport(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/resources/ResourceLocation;)V"),require=0,remap=false)
    private void tyr$teleport(Entity actor,double x,double y,double z,ResourceLocation dimension,Operation<Void> original,ItemStack keys,LivingEntity victim,LivingEntity attacker){
        original.call(actor,x,y,z,dimension);
        if(actor==attacker&&attacker instanceof Player p&&victim.level()==p.level())
            MahouDirectActions.completed(p,"mahoutsukai:proximity_projection_keys",Evidence.NATIVE_EFFECT_RETURN);
    }
}
