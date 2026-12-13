package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.function.Predicate;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each newly created native tree job gets at most one receipt for its first actual extra removal.
 * Its initial block is ordinary mining and cannot satisfy the observation. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.item.equipment.tool.terrasteel.TerraTruncatorItem$BlockSwapper",remap=false)
public abstract class BotaniaTruncatorObservationMixin {
    @Unique private BlockPos tyr$initial;
    @Unique private Player tyr$actor;
    @Unique private Level tyr$world;
    @Unique private String tyr$id;
    @Unique private boolean tyr$observed;
    @Inject(method="<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;I)V",at=@At("RETURN"),require=0,remap=false)
    private void tyr$arm(Level level,Player player,ItemStack axe,BlockPos initial,int range,CallbackInfo ci){
        String id=BotaniaDirectActions.id(player,level,axe);
        if("botania:terra_axe".equals(id)){tyr$actor=player;tyr$world=level;tyr$id=id;tyr$initial=initial.immutable();}
    }
    @WrapOperation(method="tick()Z",at=@At(value="INVOKE",target="Lvelrondevs/botania/common/item/equipment/tool/ToolCommons;removeBlockWithDrops(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/util/function/Predicate;)V"),require=0,remap=false)
    private void tyr$remove(Player player,ItemStack axe,Level level,BlockPos pos,Predicate<BlockState> test,Operation<Void> original){
        boolean observe=!tyr$observed&&tyr$actor==player&&tyr$world==level&&tyr$initial!=null&&!tyr$initial.equals(pos)
            &&tyr$id.equals(BotaniaDirectActions.id(player,level,axe));
        boolean had=observe&&!level.getBlockState(pos).isAir();
        original.call(player,axe,level,pos,test);
        if(had&&level.getBlockState(pos).isAir()&&BotaniaDirectActions.eligible(player,level)){
            tyr$observed=true;BotaniaDirectActions.completed(player,level,tyr$id,Evidence.NATIVE_EFFECT_ACCEPTED);
        }
    }
}
