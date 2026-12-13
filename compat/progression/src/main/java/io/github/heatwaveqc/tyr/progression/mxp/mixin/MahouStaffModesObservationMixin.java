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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouStaffBeamArm;

/** AOE native paid spawn; beam entity creation arms but is not itself a cast. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.mystic.MysticStaff.MysticStaff",remap=false)
public abstract class MahouStaffModesObservationMixin {
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$spawn(Level level,Entity entity,Operation<Boolean> original,Level castLevel,LivingEntity user,ItemStack held){
        boolean accepted=original.call(level,entity);
        if(accepted&&user instanceof Player p&&MahouDirectActions.eligible(p)&&level==castLevel&&level==p.level()&&entity.level()==level&&p.isUsingItem()&&p.getUseItem()==held){
            if(entity instanceof MahouStaffBeamArm beam)beam.tyr$armStaffBeam(p,held);
            else if(entity.getClass().getName().equals("stepsword.mahoutsukai.entity.mahoujin.MysticStaffAOEMahoujinEntity")&&p.getUUID().equals(MxpReflect.field(entity,"casterUUID")))
                MahouDirectActions.completed(p,"mahoutsukai:mystic_staff",Evidence.NATIVE_EFFECT_ACCEPTED);
        }
        return accepted;
    }
}
