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
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouStaffBeamArm;
import io.github.heatwaveqc.tyr.progression.foundation.MahouDirectPolicy;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** First target query in native paid beam branch, no per-tick or per-target receipts. */
@Pseudo
@Mixin(targets="stepsword.mahoutsukai.entity.mahoujin.MysticStaffBeamMahoujinEntity",remap=false)
public abstract class MahouStaffBeamObservationMixin implements MahouStaffBeamArm {
    @Unique private UUID tyr$beamActor;
    @Unique private ItemStack tyr$beamHeld;
    @Unique private boolean tyr$beamObserved;
    @Override public void tyr$armStaffBeam(Player p,ItemStack held){
        if(tyr$beamActor==null&&!tyr$beamObserved&&p.getUUID().equals(MxpReflect.call(this,"getCaster"))){
            tyr$beamActor=p.getUUID();tyr$beamHeld=held;
        }
    }
    @WrapOperation(method="bakuretsu(I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"),require=0,remap=false)
    private List<Entity> tyr$effect(Level level,Entity except,AABB area,Predicate<? super Entity> filter,Operation<List<Entity>> original){
        List<Entity> targets=original.call(level,except,area,filter);
        if(tyr$beamActor==null||tyr$beamObserved||!(level instanceof ServerLevel server))return targets;
        Entity entity=(Entity)(Object)this;
        Player p=server.getServer().getPlayerList().getPlayer(tyr$beamActor);
        boolean live=p!=null&&MahouDirectActions.eligible(p)&&p.level()==level&&entity.isAlive()&&server.getEntity(entity.getId())==entity&&tyr$beamActor.equals(MxpReflect.call(this,"getCaster"));
        boolean held=live&&p.isUsingItem()&&p.getUseItem()==tyr$beamHeld;
        if(MahouDirectPolicy.channel(true,tyr$beamObserved,live,held)){
            tyr$beamObserved=true;
            MahouDirectActions.completed(p,"mahoutsukai:mystic_staff",Evidence.NATIVE_EFFECT_ACCEPTED);
        }
        tyr$beamHeld=null;tyr$beamActor=null;
        return targets;
    }
}
