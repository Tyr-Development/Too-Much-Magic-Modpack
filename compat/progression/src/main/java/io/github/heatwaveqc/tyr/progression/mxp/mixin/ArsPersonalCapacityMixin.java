package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.ArsResourceMath;
import io.github.heatwaveqc.tyr.progression.foundation.MagicSkillMath;
import io.github.heatwaveqc.tyr.progression.runtime.MagicSkillRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Exact Ars Nouveau 5.13.5: native learned mana is the max_mana_mod ADD_VALUE.
 * Adjust the one native query before MaxManaCalcEvent and reserve. No mutation
 * of the base attribute, earned progression, gear, current mana or recovery. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.api.util.ManaUtil",remap=false)
public abstract class ArsPersonalCapacityMixin {
    @WrapOperation(method="calcMaxMana(Lnet/minecraft/world/entity/player/Player;)Lcom/hollingsworth/arsnouveau/api/util/ManaUtil$Mana;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"),
        require=0,remap=false)
    private static double tyr$personalCapacity(AttributeInstance attribute,Operation<Double> original,Player player){
        double nativeValue=original.call(attribute);
        if(!(player instanceof ServerPlayer p)||!ModList.get().getModContainerById("ars_nouveau")
            .filter(c->c.getModInfo().getVersion().toString().equals("5.13.5")).isPresent())return nativeValue;
        AttributeModifier earned=attribute.getModifier(ResourceLocation.fromNamespaceAndPath("ars_nouveau","max_mana_mod"));
        if(earned==null||earned.operation()!=AttributeModifier.Operation.ADD_VALUE)return nativeValue;
        double rate=MagicSkillRuntime.contribution(p,"magic_resource_capacity","ars_nouveau:personal_mana",MagicSkillMath.LARGE_PERSONAL_CAPACITY_LIMIT);
        return ArsResourceMath.capacity(nativeValue,earned.amount(),rate);
    }
}
