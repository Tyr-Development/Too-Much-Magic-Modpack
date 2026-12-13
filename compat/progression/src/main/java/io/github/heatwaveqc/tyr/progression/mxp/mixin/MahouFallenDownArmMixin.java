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
import org.spongepowered.asm.mixin.Unique;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouFallenDownChannel;

/** Native successful preparation only arms the exact live spell; does not publish a receipt. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.secret.FallenDownSpellScroll",remap=false)
public abstract class MahouFallenDownArmMixin {
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$arm(Level level,Entity channel,Operation<Boolean> original,Level castLevel,LivingEntity actor){
        boolean accepted=original.call(level,channel);
        if(accepted&&actor instanceof Player p&&castLevel==level&&channel.level()==level
            &&channel instanceof MahouFallenDownChannel armed&&MahouDirectActions.liveOwned(channel,p)){
            ItemStack held=p.getUseItem();
            if(MahouDirectActions.fallenDownHeld(p,held))armed.tyr$armFallenDown(p,held);
        }
        return accepted;
    }
}
