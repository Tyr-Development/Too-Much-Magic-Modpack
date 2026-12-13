package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouDirectActions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.item.ItemStack;

/** Observe the actual spell return, not shouldConsume, initial payment, or the use animation. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.item.spells.SpellScroll",remap=false)
public abstract class MahouScrollObservationMixin {
    @WrapOperation(method="shouldConsume(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;ZLnet/minecraft/world/item/ItemStack;)Z",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/item/spells/SpellScroll;doSpell(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;Lnet/minecraft/world/item/ItemStack;)Z"),require=0,remap=false)
    private boolean tyr$spell(@Coerce Object scroll,Player player,@Coerce Object mahou,ItemStack stack,Operation<Boolean> original){
        String id=MahouDirectActions.scrollId(scroll,player,stack);
        boolean result=original.call(scroll,player,mahou,stack);
        MahouDirectActions.scrollCompleted(player,id,result);
        return result;
    }
}
