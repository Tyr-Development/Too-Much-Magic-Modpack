package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.world.food.FoodData;

/** Observe actual hunger/saturation restoration, not every native mana drain. */
@Pseudo
@Mixin(targets={"velrondevs.botania.common.item.relic.FruitOfGrisaiaItem","velrondevs.extrabotany.common.item.relic.void_archives.variants.FruitOfGrisaia"},remap=false)
public abstract class BotaniaGrisaiaObservationMixin {
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V"),require=0,remap=false)
    private void tyr$restore(FoodData food,int amount,float saturation,Operation<Void> original,Level level,LivingEntity actor,ItemStack stack){
        int before=food.getFoodLevel();float sat=food.getSaturationLevel();
        original.call(food,amount,saturation);
        if(actor instanceof Player p&&p.getFoodData()==food&&(food.getFoodLevel()>before||food.getSaturationLevel()>sat)){
            String id=BotaniaDirectActions.id(p,level,stack);
            if("botania:infinite_fruit".equals(id)||io.github.heatwaveqc.tyr.progression.mxp.hooks.ExtraBotanyArchiveIdentity.selected(p,level,stack,"fruit_of_grisaia"))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        }
    }
}
