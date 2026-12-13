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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouEnclosureArm;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;

/** First funded native layer only, not placement, later layers or restored automation. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.tile.boundary.RaiseEnclosureBarrierMahoujinTileEntity",remap=false)
public abstract class MahouEnclosureEffectMixin implements MahouEnclosureArm {
    @Unique private UUID tyr$enclosureActor;
    @Unique private boolean tyr$enclosureObserved;
    @Override public void tyr$armEnclosure(Player player){
        BlockEntity tile=(BlockEntity)(Object)this;
        if(MahouDirectActions.eligible(player)&&tile.getLevel()==player.level()&&player.getUUID().equals(MxpReflect.call(this,"getCasterUUID"))&&!tyr$enclosureObserved&&Integer.valueOf(0).equals(MxpReflect.field(this,"numTimesRaised")))
            tyr$enclosureActor=player.getUUID();
    }
    @WrapOperation(method="mahoujinTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lstepsword/mahoutsukai/tile/MahoujinTickingTileEntity;)V",
        at=@At(value="INVOKE",target="Lstepsword/mahoutsukai/tile/boundary/RaiseEnclosureBarrierMahoujinTileEntity;raiseEnclosure()V"),require=0,remap=false)
    private void tyr$raise(@Coerce Object receiver,Operation<Void> original){
        original.call(receiver);
        if(tyr$enclosureActor==null||tyr$enclosureObserved)return;
        BlockEntity tile=(BlockEntity)(Object)this;
        if(!(tile.getLevel() instanceof ServerLevel level)||level.getBlockEntity(tile.getBlockPos())!=tile)return;
        Player actor=level.getServer().getPlayerList().getPlayer(tyr$enclosureActor);
        tyr$enclosureObserved=true;
        tyr$enclosureActor=null;
        if(actor!=null&&actor.level()==level&&actor.getUUID().equals(MxpReflect.call(this,"getCasterUUID")))
            MahouDirectActions.completed(actor,"mahoutsukai:scroll_boundary_raise_enclosure",Evidence.NATIVE_EFFECT_RETURN);
    }
}
