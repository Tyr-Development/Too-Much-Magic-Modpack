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
import org.spongepowered.asm.mixin.Unique;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouFallenDownChannel;
import io.github.heatwaveqc.tyr.progression.foundation.MahouDirectPolicy;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** Both modes: the target query is reachable only in the funded, past-windup effect branch.
 * No restored-entity or repeated upkeep receipts. One observation of active effect, not hit proof. */
@Pseudo
@Mixin(targets={
    "stepsword.mahoutsukai.entity.mahoujin.FallenDownEntity",
    "stepsword.mahoutsukai.entity.mahoujin.FallenDownBeamEntity"
},remap=false)
public abstract class MahouFallenDownPulseMixin implements MahouFallenDownChannel {
    @Unique private UUID tyr$actor;
    @Unique private ItemStack tyr$held;
    @Unique private boolean tyr$observed;
    @Override public void tyr$armFallenDown(Player player,ItemStack held){
        if(tyr$actor==null&&!tyr$observed){tyr$actor=player.getUUID();tyr$held=held;}
    }
    @WrapOperation(method="tick()V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"),require=0,remap=false)
    private List<Entity> tyr$effect(Level level,Entity except,AABB bounds,Predicate<? super Entity> predicate,Operation<List<Entity>> original){
        List<Entity> targets=original.call(level,except,bounds,predicate);
        if(tyr$actor==null||tyr$observed||!(level instanceof ServerLevel server))return targets;
        Entity channel=(Entity)(Object)this;
        Player player=server.getServer().getPlayerList().getPlayer(tyr$actor);
        boolean live=player!=null&&except==channel&&MahouDirectActions.liveOwned(channel,player);
        boolean held=live&&MahouDirectActions.fallenDownHeld(player,tyr$held);
        if(MahouDirectPolicy.channel(true,tyr$observed,live,held)){
            tyr$observed=true;
            tyr$held=null;
            MahouDirectActions.completed(player,"mahoutsukai:scroll_fallen_down",Evidence.NATIVE_EFFECT_ACCEPTED);
        }else{
            tyr$actor=null;tyr$held=null;
        }
        return targets;
    }
}
