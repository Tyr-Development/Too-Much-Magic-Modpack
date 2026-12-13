package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.EventPriority;
import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;

/** Surface-constrained hover, not flight or position teleportation. */
public final class HoverRuntime {
    private HoverRuntime(){}
    public static final String POWER="tyr_progression:surface_hover";
    private static final double HEIGHT=0.35, REACH=0.65;
    private static final ResourceLocation SPEED=ResourceLocation.fromNamespaceAndPath("tyr_progression","surface_hover_speed");
    private static final Map<ServerPlayer,Integer> INTERRUPTED=new WeakHashMap<>();
    public static void register(){
        ActivationHooks.register("surface_hover",new io.github.heatwaveqc.tyr.progression.foundation.ActivationLifecycle.Hooks<ServerPlayer>(){
            public void changed(ServerPlayer p){PassivePowers.reconcile(p,true);}
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e)->INTERRUPTED.clear());
        PassivePowers.register(POWER,p->granted(p)?Set.of("tyr_progression:owned_surface_hover"):Set.of());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,HoverRuntime::knockback);
        NeoForge.EVENT_BUS.addListener(HoverRuntime::tick);
        NeoForge.EVENT_BUS.addListener(HoverRuntime::logout);
    }
    private static boolean granted(ServerPlayer p){
        Integer until=INTERRUPTED.get(p);
        if(until!=null&&p.tickCount<until)return false;
        if(until!=null)INTERRUPTED.remove(p);
        return ownsHover(p);
    }
    private static boolean ownsHover(ServerPlayer p){
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p)
            &&!(p instanceof net.neoforged.neoforge.common.util.FakePlayer)
            &&ActiveEffects.has(p,"surface_hover");
    }
    private static boolean pose(Player p){
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!p.isPassenger()&&!p.isFallFlying()
            &&!p.getAbilities().flying&&!p.isSwimming()&&!p.isSleeping()&&!p.isCrouching()
            &&!p.isEyeInFluid(FluidTags.WATER)&&!p.isEyeInFluid(FluidTags.LAVA)
            &&p.getDeltaMovement().y<=0.24&&p.getDeltaMovement().y>=-0.35&&p.fallDistance<=1.5f;
    }
    /** A nearby collision surface or actual water/lava surface below the feet.
     * No floating over a void, no fluid ascent from immersion, no chunk loads. */
    private static double gap(Player p){
        AABB b=p.getBoundingBox();double y=b.minY;
        AABB probe=new AABB(b.minX+0.04,y-REACH,b.minZ+0.04,b.maxX-0.04,y+0.015,b.maxZ-0.04);
        double top=Double.NEGATIVE_INFINITY;
        for(var shape:p.level().getBlockCollisions(p,probe))for(AABB box:shape.toAabbs()){
            if(box.maxY<=y+0.015&&box.maxY>=y-REACH)top=Math.max(top,box.maxY);
        }
        var pos=BlockPos.containing(p.getX(),y,p.getZ());
        for(var at:new BlockPos[]{pos,pos.below()}){
            if(!p.level().hasChunkAt(at))continue;
            var fluid=p.level().getFluidState(at);
            if(!fluid.is(FluidTags.WATER)&&!fluid.is(FluidTags.LAVA))continue;
            double surface=at.getY()+fluid.getHeight(p.level(),at);
            if(surface<=y+0.10&&surface>=y-REACH)top=Math.max(top,surface);
        }
        return y-top;
    }
    private static boolean permitted(Player p){
        return p instanceof ServerPlayer s?granted(s):p.level().isClientSide()&&ClientPowerSnapshot.leased(p,POWER);
    }
    public static boolean hovering(Player p){
        if(!permitted(p)||!pose(p))return false;
        double gap=gap(p);
        return Double.isFinite(gap)&&(gap>=HEIGHT||p.level().noCollision(p,p.getBoundingBox().move(0,HEIGHT-gap,0)));
    }
    private static void tick(PlayerTickEvent.Post event){
        Player p=event.getEntity();
        // Client prediction uses the existing owner-only leased permission.
        boolean active=hovering(p);
        if(p instanceof ServerPlayer s)updateSpeed(s,active);
        if(!active)return;
        double error=HEIGHT-gap(p);
        double lift=Math.max(-0.12,Math.min(0.16,error*0.45));
        if(lift>0&&!p.level().noCollision(p,p.getBoundingBox().move(0,lift,0)))return;
        var velocity=p.getDeltaMovement();
        p.setDeltaMovement(velocity.x,lift,velocity.z);
        // Reset only already-small fall distance while supported; never catch a damaging fall.
        p.fallDistance=0;
        // Native collision, jump, damage and movement validation remain active.
    }
    private static void updateSpeed(ServerPlayer p,boolean hovering){
        var attribute=p.getAttribute(Attributes.MOVEMENT_SPEED);
        if(attribute==null)return;
        double next=hovering?Math.min(1,ActiveEffects.type(p,"hover_speed").stream()
            .mapToDouble(a->a.effect().amountPerRank()*a.rank()).sum()):0;
        var old=attribute.getModifier(SPEED);
        if(old!=null&&old.amount()==next)return;
        if(old!=null)attribute.removeModifier(SPEED);
        if(next>0)attribute.addTransientModifier(new AttributeModifier(SPEED,next,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
    private static void knockback(LivingKnockBackEvent event){
        if(event.isCanceled()||event.getStrength()<=0||!(event.getEntity() instanceof ServerPlayer p)||!ownsHover(p))return;
        INTERRUPTED.put(p,p.tickCount+40);
        updateSpeed(p,false);
        PassivePowers.reconcile(p,true);
    }
    private static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer p){INTERRUPTED.remove(p);updateSpeed(p,false);}
    }
}
