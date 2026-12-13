package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.foundation.BlinkPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.ReactionPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.DetectionPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.CreatureFriendship;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Native linkage occurs only on execution, never during parser binding. */
final class ReactionNative {
    private ReactionNative(){}
    static boolean blink(ServerPlayer p,BlinkPolicy policy) {
        if (p.isSpectator() || p.isPassenger()) return false;
        double max = policy.range();
        long delay = policy.cooldown();
        long now = p.serverLevel().getGameTime();
        if (policy.coolingDown(now,ProgressionApi.mode(p,"tyr_progression:blink_until","0"))) return false;

        Vec3 eye = p.getEyePosition();
        Vec3 forward = p.getLookAngle().normalize();
        HitResult hit = p.pick(max,0,false);
        double visible = Math.min(max,eye.distanceTo(hit.getLocation())-0.35);
        Vec3 chosen = null;
        // Farthest safe step along visible ray. Keeps both head and feet collision-free.
        for (double d = 1.5; d <= visible; d += 0.25) {
            Vec3 feet = eye.add(forward.scale(d)).subtract(0,p.getEyeHeight(),0);
            BlockPos floor = BlockPos.containing(feet.x,feet.y-0.15,feet.z);
            BlockPos destination = BlockPos.containing(feet);
            if (!p.serverLevel().hasChunkAt(destination)
                    || !p.serverLevel().getWorldBorder().isWithinBounds(destination)) break;
            if (p.serverLevel().getBlockState(floor).getCollisionShape(p.serverLevel(),floor).isEmpty())
                continue;
            if (!p.serverLevel().getFluidState(destination).isEmpty()) continue;
            if (!p.serverLevel().noCollision(p,p.getBoundingBox().move(feet.subtract(p.position()))))
                continue;
            chosen = feet;
        }
        if (chosen == null || chosen.distanceTo(p.position()) < 1.0) return false;
        p.teleportTo(p.serverLevel(),chosen.x,chosen.y,chosen.z,
            java.util.Set.of(),p.getYRot(),p.getXRot());
        ProgressionApi.setMode(p,"tyr_progression:blink_until",Long.toString(now+delay));
        return true;
    }

    static void arrowImpact(ServerPlayer defender, ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)
                || arrow instanceof ThrownTrident || arrow.getOwner() == defender
                || !defender.getMainHandItem().isEmpty() || !defender.getOffhandItem().isEmpty()
                || event.isCanceled()) return;
        Vec3 incoming = arrow.getDeltaMovement();
        if (incoming.lengthSqr() < 0.001
                || !ReactionPolicy.aimed(defender.getLookAngle().dot(incoming.normalize().scale(-1)))) return;
        // Store only pickup-allowed physical ammo; never materialize creative/infinity arrows.
        ItemStack recovered = arrow.pickup == AbstractArrow.Pickup.ALLOWED ?
            arrow.getPickupItemStackOrigin().copy() : ItemStack.EMPTY;
        event.setCanceled(true);
        arrow.discard();
        if (!recovered.isEmpty()) {
            if (!defender.getInventory().add(recovered) && !recovered.isEmpty())
                defender.drop(recovered,false);
        }
    }


    static boolean kiss(ServerPlayer p,PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !p.getMainHandItem().isEmpty())
            return false;
        if (event.getTarget() instanceof Creeper creeper
                && CreatureFriendship.kiss(p,creeper)) {
            // Record the trial only after the authoritative friendship was applied.
            ProgressionApi.recordExternal(p,"tyr_progression:creeper_kissed");
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return true;
        }
        return false;
    }

    static void lava(ServerPlayer p,LivingIncomingDamageEvent event){
        if(event.getEntity()==p&&event.getSource().is(DamageTypes.LAVA)&&!p.isOnFire())
            event.setAmount(ReactionPolicy.lavaAmount(event.getAmount(),true,false));
    }
    static void detection(ServerPlayer p,LivingChangeTargetEvent event,DetectionPolicy policy,DetectionPolicy.Contributions c,int rank){
        if(event.getEntity() instanceof Monster mob&&Selectors.entity(policy.selector(),mob)
            &&(!policy.sneakOnly()||p.isCrouching()))c.add(policy,rank);
    }
    static boolean neutralizes(LivingChangeTargetEvent event,String selector){
        return event.getEntity() instanceof Mob mob&&Selectors.entity(selector,mob);
    }
}
