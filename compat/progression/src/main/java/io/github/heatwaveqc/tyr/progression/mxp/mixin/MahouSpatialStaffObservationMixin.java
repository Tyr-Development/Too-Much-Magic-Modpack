package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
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
import net.minecraft.world.phys.Vec3;

/** Count actual displacement, not preparatory circle, mana draw, or ordinary attacks. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.mystic.SpatialDisorientation.SpatialDisorientationStaff",remap=false)
public abstract class MahouSpatialStaffObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",require=0,remap=false)
    private void tyr$area(Level level,LivingEntity actor,ItemStack held,int remaining,Operation<Void> original){
        if(!(actor instanceof Player p)||!MahouDirectActions.eligible(p)||p.level()!=level||!p.isUsingItem()||p.getUseItem()!=held){
            original.call(level,actor,held,remaining);return;
        }
        tyr$scope.around(p,()->original.call(level,actor,held,remaining),
            ()->MahouDirectActions.completed(p,"mahoutsukai:spatial_disorientation_staff",Evidence.NATIVE_EFFECT_RETURN));
    }
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/item/spells/mystic/SpatialDisorientation/SpatialDisorientationStaff;boop(Lnet/minecraft/world/entity/Entity;FDDD)V"),require=0,remap=false)
    private void tyr$areaEffect(@Coerce Object staff,Entity target,float strength,double x,double y,double z,Operation<Void> original,Level castLevel,LivingEntity actor){
        Vec3 before=target.getDeltaMovement();
        original.call(staff,target,strength,x,y,z);
        Vec3 after=target.getDeltaMovement();
        tyr$scope.accept(actor,actor instanceof Player p&&p.isUsingItem()&&target.level()==castLevel&&actor.level()==castLevel&&tyr$changed(before,after));
    }
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/item/spells/mystic/SpatialDisorientation/SpatialDisorientationStaff;boop(Lnet/minecraft/world/entity/Entity;FDDD)V"),require=0,remap=false)
    private void tyr$targetEffect(@Coerce Object staff,Entity target,float strength,double x,double y,double z,Operation<Void> original,ItemStack held,Level castLevel,LivingEntity actor){
        Vec3 before=target.getDeltaMovement();
        original.call(staff,target,strength,x,y,z);
        if(actor instanceof Player p&&target.level()==castLevel&&p.level()==castLevel&&tyr$changed(before,target.getDeltaMovement()))
            MahouDirectActions.completed(p,"mahoutsukai:spatial_disorientation_staff",Evidence.NATIVE_EFFECT_RETURN);
    }
    @Unique private static boolean tyr$changed(Vec3 before,Vec3 after){
        return Double.isFinite(after.x)&&Double.isFinite(after.y)&&Double.isFinite(after.z)&&!after.equals(before);
    }
}
