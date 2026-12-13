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
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Conjuring the item is a spell; ignored addItem failure is not success. */
@Pseudo
@Mixin(targets={
    "stepsword.mahoutsukai.item.spells.mystic.MysticStaffSpellScroll",
    "stepsword.mahoutsukai.item.spells.mystic.SpatialDisorientationSpellScroll",
    "stepsword.mahoutsukai.item.spells.projection.TreasuryProjectionSpellScroll",
    "stepsword.mahoutsukai.item.spells.projection.WeaponShooterSpellScroll"
},remap=false)
public abstract class MahouConjurationObservationMixin {
    @WrapOperation(method="doSpell(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;Lnet/minecraft/world/item/ItemStack;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;addItem(Lnet/minecraft/world/item/ItemStack;)Z"),require=0,remap=false)
    private boolean tyr$conjure(Player recipient,ItemStack created,Operation<Boolean> original,Player caster,@Coerce Object mahou,ItemStack scroll){
        boolean accepted=original.call(recipient,created);
        if(accepted&&recipient==caster&&!scroll.isEmpty()&&(Object)this==scroll.getItem()){
            String id=BuiltInRegistries.ITEM.getKey(scroll.getItem()).toString();
            MahouDirectActions.completed(caster,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        }
        return accepted;
    }
}
