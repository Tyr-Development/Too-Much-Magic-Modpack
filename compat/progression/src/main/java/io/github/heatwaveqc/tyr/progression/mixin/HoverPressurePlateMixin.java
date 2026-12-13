package io.github.heatwaveqc.tyr.progression.mixin;

import io.github.heatwaveqc.tyr.progression.runtime.HoverRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keep native plate counting and filter only actual hovering players.
 * Does not alter tripwire, sculk sensors, interaction or unrelated entities. */
@Mixin(BasePressurePlateBlock.class)
public abstract class HoverPressurePlateMixin {
    @Inject(method="getEntityCount",at=@At("RETURN"),cancellable=true)
    private static void tyr$excludeHover(Level level,AABB box,Class<? extends Entity> type,CallbackInfoReturnable<Integer> cir){
        if(level.isClientSide()||cir.getReturnValueI()==0||!type.isAssignableFrom(ServerPlayer.class))return;
        int excluded=0;
        for(ServerPlayer player:level.getEntitiesOfClass(ServerPlayer.class,box,p->!p.isSpectator()&&!p.isIgnoringBlockTriggers())){
            if(HoverRuntime.hovering(player))excluded++;
        }
        if(excluded>0)cir.setReturnValue(Math.max(0,cir.getReturnValueI()-excluded));
    }
}
