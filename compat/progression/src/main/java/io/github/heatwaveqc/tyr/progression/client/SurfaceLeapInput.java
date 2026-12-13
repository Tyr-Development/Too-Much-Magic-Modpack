package io.github.heatwaveqc.tyr.progression.client;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.network.AbilityNetwork;
import io.github.heatwaveqc.tyr.progression.runtime.ClientPowerSnapshot;
import io.github.heatwaveqc.tyr.progression.runtime.SurfaceLeap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Observe the existing jump key, not a second keybind or client-side grant. */
@EventBusSubscriber(modid=ProgressionMod.MOD_ID,value=Dist.CLIENT)
public final class SurfaceLeapInput {
    private SurfaceLeapInput(){}
    private static LocalPlayer previous;
    private static boolean held;
    @SubscribeEvent public static void tick(ClientTickEvent.Pre event){
        var mc=Minecraft.getInstance();
        var p=mc.player;
        boolean down=mc.options.keyJump.isDown();
        if(p!=previous){previous=p;held=down;return;}
        boolean pressed=down&&!held;
        held=down;
        if(p==null||mc.screen!=null||!pressed||!ClientPowerSnapshot.active(p,SurfaceLeap.POWER)
            ||!Double.isFinite(SurfaceLeap.depth(p)))return;
        PacketDistributor.sendToServer(new AbilityNetwork.Action("surface_leap"));
    }
}
