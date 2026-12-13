package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 1.9.588: the tome admission threshold and its own post-action cooldown only. */
@Pseudo
@Mixin(targets="tamaized.voidscape.item.SpellTomeItem",remap=false)
public abstract class VoidscapeTomeTimingMixin {
    @ModifyConstant(method="releaseUsing",constant=@Constant(intValue=15),require=0,remap=false)
    private int tyr$charge(int threshold,ItemStack stack,Level level,LivingEntity caster,int timeLeft){
        return NativeSpellTiming.strictCastThreshold(caster,"voidscape:spell_tome",threshold);
    }
    @WrapOperation(method="releaseUsing",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemCooldowns;addCooldown(Lnet/minecraft/world/item/Item;I)V"),require=0,remap=false)
    private void tyr$tomeCooldown(ItemCooldowns cooldowns,Item item,int ticks,Operation<Void> original,
        ItemStack stack,Level level,LivingEntity caster,int timeLeft){
        original.call(cooldowns,item,NativeSpellTiming.cooldown(caster,"voidscape:spell_tome",ticks));
    }
}
