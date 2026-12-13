package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.FluidHarvestEffects;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** All event listeners and the native cancellation gate have completed at getDrops. */
@Mixin(value=CommonHooks.class,remap=false)
public abstract class FinalBlockDropRoutingMixin {
    @WrapOperation(method="handleBlockDrops",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/event/level/BlockDropsEvent;getDrops()Ljava/util/List;",remap=false),remap=false)
    private static List<ItemEntity> tmm$route(BlockDropsEvent event,Operation<List<ItemEntity>> original){
        return FluidHarvestEffects.route(event,original.call(event));
    }
}
