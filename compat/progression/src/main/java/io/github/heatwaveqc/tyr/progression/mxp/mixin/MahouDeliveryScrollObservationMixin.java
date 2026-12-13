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
import net.minecraft.core.registries.BuiltInRegistries;

/** Native scroll returns ignore delivery failure; coalesce inventory/drop success per invocation. */
@Pseudo
@Mixin(targets={
    "stepsword.mahoutsukai.item.spells.secret.ProbabilityAlterSpellScroll",
    "stepsword.mahoutsukai.item.spells.projection.ProximityProjectionSpellScroll",
    "stepsword.mahoutsukai.item.spells.secret.PresenceConcealmentSpellScroll"
},remap=false)
public abstract class MahouDeliveryScrollObservationMixin {
    @WrapMethod(method="doSpell(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;Lnet/minecraft/world/item/ItemStack;)Z",require=0,remap=false)
    private boolean tyr$cast(Player caster,@Coerce Object mahou,ItemStack scroll,Operation<Boolean> original){
        if(!MahouDirectActions.eligible(caster)||scroll.isEmpty()||(Object)this!=scroll.getItem())
            return original.call(caster,mahou,scroll);
        String id=BuiltInRegistries.ITEM.getKey(scroll.getItem()).toString();
        return MahouThirdPassScope.delivery(caster,id,()->original.call(caster,mahou,scroll));
    }
    @WrapOperation(method="doSpell(Lnet/minecraft/world/entity/player/Player;Lstepsword/mahoutsukai/datacomponents/scrollmahou/ScrollMahou;Lnet/minecraft/world/item/ItemStack;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;addItem(Lnet/minecraft/world/item/ItemStack;)Z"),require=0,remap=false)
    private boolean tyr$insert(Player recipient,ItemStack item,Operation<Boolean> original){
        boolean accepted=original.call(recipient,item);
        MahouThirdPassScope.delivered(recipient,accepted);
        return accepted;
    }
}
