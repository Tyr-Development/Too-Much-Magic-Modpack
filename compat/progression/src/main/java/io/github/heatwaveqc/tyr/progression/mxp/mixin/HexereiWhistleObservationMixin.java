package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.foundation.FeyWitchActionPolicy;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.FeyWitchDirectActions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Capture the originating whistle before native wear; actual changed bound broom arrival only. */
@Pseudo
@Mixin(targets="net.joefoxe.hexerei.item.custom.WhistleItem",remap=false)
public abstract class HexereiWhistleObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapMethod(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",require=0,remap=false)
    private InteractionResultHolder<ItemStack> tyr$call(Level level,Player p,InteractionHand hand,Operation<InteractionResultHolder<ItemStack>> original){
        String id=FeyWitchDirectActions.id(p,level,p.getItemInHand(hand),"hexerei");
        return tyr$scope.around(p,()->original.call(level,p,hand),()->{
            if("hexerei:broom_whistle".equals(id))FeyWitchDirectActions.completed(p,level,"hexerei",id);
        });
    }
    @WrapOperation(method="use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
        at=@At(value="INVOKE",target="Lnet/joefoxe/hexerei/client/renderer/entity/custom/BroomEntity;teleportTo(DDD)V"),require=0,remap=false)
    private void tyr$arrive(@Coerce Object broom,double x,double y,double z,Operation<Void> original,Level level,Player p){
        Vec3 before=broom instanceof Entity e?e.position():null;
        original.call(broom,x,y,z);
        if(before!=null&&broom instanceof Entity e&&level instanceof ServerLevel server){
            boolean live=e.isAlive()&&server.getEntity(e.getId())==e;
            tyr$scope.accept(p,FeyWitchActionPolicy.whistle("hexerei:broom_whistle",live,p.level()==level&&e.level()==level,
                !before.equals(e.position()),e.position().distanceToSqr(x,y,z)<1e-6));
        }
    }
}
