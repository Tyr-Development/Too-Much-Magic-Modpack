package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.SurfaceLeapMath;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** One intentional, server-authorized surface impulse; never grants flight. */
public final class SurfaceLeap {
    private SurfaceLeap(){}
    public static final String POWER="tyr_progression:surface_leap";
    private static final Map<UUID,Long> LAST=new HashMap<>();
    public static void register(){
        PassivePowers.register(POWER,p->height(p)>0?Set.of("tyr_progression:owned_surface_leap"):Set.of());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event)->LAST.clear());
    }
    private static boolean usable(ServerPlayer p){
        var server=p.getServer();
        return server!=null&&server.isSameThread()&&server.getPlayerList().getPlayer(p.getUUID())==p
            &&p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p)
            &&!(p instanceof net.neoforged.neoforge.common.util.FakePlayer);
    }
    static double height(ServerPlayer p){
        if(!usable(p))return 0;
        double height=0;
        for(var a:ActiveEffects.type(p,"surface_leap")){
            if(a.effect().type().equals("surface_leap"))
                height=Math.max(height,a.effect().amountPerRank()*a.rank());
        }
        return Math.min(SurfaceLeapMath.MAX_HEIGHT,height);
    }
    /** Feet must be within the top .35 blocks of a local water column. No chunk loads. */
    public static double depth(Player p){
        if(!p.isAlive()||p.isCreative()||p.isSpectator()||p.isPassenger()||p.isSleeping()
            ||p.onGround()||p.isFallFlying()||p.getAbilities().flying||p.isNoGravity()
            ||!p.isInWater()||p.isInLava()||p.isEyeInFluid(FluidTags.WATER)
            ||p.hasEffect(MobEffects.LEVITATION))return Double.NaN;
        var level=p.level();
        var pos=BlockPos.containing(p.getX(),p.getY(),p.getZ());
        if(!level.hasChunkAt(pos)||!level.hasChunkAt(pos.above()))return Double.NaN;
        var fluid=level.getFluidState(pos);
        if(!fluid.is(FluidTags.WATER)||level.getFluidState(pos.above()).is(FluidTags.WATER))
            return Double.NaN;
        double depth=pos.getY()+fluid.getHeight(level,pos)-p.getY();
        return SurfaceLeapMath.nearSurface(depth)?depth:Double.NaN;
    }
    public static boolean request(ServerPlayer p){
        if(!usable(p))return false;
        double height=height(p),depth=depth(p);
        if(height<=0||!SurfaceLeapMath.nearSurface(depth))return false;
        long now=p.getServer().overworld().getGameTime();
        Long last=LAST.get(p.getUUID());
        if(last!=null&&now>=last&&now-last<20)return false;
        double v=SurfaceLeapMath.launch(height,depth,p.getAttributeValue(Attributes.GRAVITY));
        if(v<=0||p.getDeltaMovement().y>=v)return false;
        LAST.put(p.getUUID(),now);
        var movement=p.getDeltaMovement();
        p.setDeltaMovement(movement.x,v,movement.z);
        p.hurtMarked=true;
        return true;
    }
    public static void forget(ServerPlayer p){LAST.remove(p.getUUID());}
}
