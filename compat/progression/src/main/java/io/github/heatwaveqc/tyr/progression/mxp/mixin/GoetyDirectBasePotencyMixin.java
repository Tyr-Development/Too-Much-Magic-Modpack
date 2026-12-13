package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.SpellExecutionMagnitude;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Only explicit source-audited direct damage methods. WandUtil.damageMultiply
 * remains unchanged globally, including servant attacks and unrelated spells.
 * Both random range endpoints use the same snapshot, not repeated application
 * to the final damage or the downstream chain/explosion/carrier. */
@Pseudo
@Mixin(targets={
    "com.Polarice3.Goety.common.magic.spells.storm.LightningSpell",
    "com.Polarice3.Goety.common.magic.spells.storm.ThunderboltSpell",
    "com.Polarice3.Goety.common.magic.spells.abyss.WaterJetSpell",
    "com.Polarice3.Goety.common.magic.spells.frost.FrostNovaSpell",
    "com.Polarice3.Goety.common.magic.spells.nether.FireBlastSpell"
},remap=false)
public abstract class GoetyDirectBasePotencyMixin {
    @WrapOperation(method="SpellResult(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V",
        at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/utils/WandUtil;damageMultiply()F"),
        require=0,remap=false)
    private float tyr$baseMultiplier(Operation<Float> original,ServerLevel world,LivingEntity caster,
        ItemStack staff,@Coerce Object stats){
        return SpellExecutionMagnitude.scale(this,caster,world,staff,original.call());
    }
}
