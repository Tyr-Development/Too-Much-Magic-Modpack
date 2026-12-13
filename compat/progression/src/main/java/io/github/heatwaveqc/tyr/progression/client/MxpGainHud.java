package io.github.heatwaveqc.tyr.progression.client;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.foundation.MxpFeedbackMath;
import io.github.heatwaveqc.tyr.progression.network.MxpGainNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import java.lang.ref.WeakReference;
import java.math.BigDecimal;

/** Transient, server-driven MXP overlay. Does not replace vanilla XP. */
@EventBusSubscriber(modid=ProgressionMod.MOD_ID,value=Dist.CLIENT)
public final class MxpGainHud {
    private MxpGainHud(){}
    private static final int HOLD=60,FADE=20;
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(ProgressionMod.MOD_ID,"textures/gui/mxp_gain.png");
    private static WeakReference<LocalPlayer> owner=new WeakReference<>(null);
    private static int received=-1;
    private static long level;
    private static double fraction;
    private static BigDecimal earned=BigDecimal.ZERO;
    public static void accept(MxpGainNetwork.Gain gain){
        var p=Minecraft.getInstance().player;
        if(p==null||gain.level()<0||!Double.isFinite(gain.fraction())||gain.fraction()<0||gain.fraction()>1)return;
        try{
            BigDecimal delta=new BigDecimal(gain.amount());
            if(delta.signum()<=0||Math.abs((long)delta.scale())>128)return;
            boolean burst=p==owner.get()&&p.tickCount>=received&&p.tickCount-received<HOLD+FADE;
            earned=burst?earned.add(delta):delta;
            owner=new WeakReference<>(p);received=p.tickCount;level=gain.level();fraction=gain.fraction();
        }catch(NumberFormatException ignored){}
    }
    private static int alpha(int rgb,int a){return (a<<24)|(rgb&0xffffff);}
    private static int visibleAlpha(){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||p!=owner.get()||!p.isAlive()||p.isSpectator()||p.isCreative()||mc.options.hideGui||mc.screen!=null||received<0)return 0;
        return MxpFeedbackMath.alpha(p.tickCount-received,HOLD,FADE);
    }
    private static int barY(int guiHeight){
        var p=Minecraft.getInstance().player;
        int healthRows=Math.max(1,(int)Math.ceil((p.getMaxHealth()+p.getAbsorptionAmount())/20.0));
        // Above vanilla health, armor, air/vehicle indicators and actionbar.
        int y=guiHeight-90-Math.min(48,(healthRows-1)*5);
        if(p.getVehicle()!=null||p.isUnderWater())y-=12;
        return y;
    }
    /** Reserve vertical space for our own challenge overlay only while actually visible. */
    public static int challengeBottom(int width,int height,int normalBottom){
        if(visibleAlpha()<8||width<120||barY(height)<18)return normalBottom;
        return Math.min(normalBottom,barY(height)-16);
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post event){
        int a=visibleAlpha();if(a<8)return;
        var mc=Minecraft.getInstance();var g=event.getGuiGraphics();
        int width=Math.min(184,g.guiWidth()-20);if(width<100)return;
        int x=(g.guiWidth()-width)/2,y=barY(g.guiHeight());if(y<18)return;
        int filled=(int)Math.round((width-2)*fraction);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f,1f,1f,a/255f);
        try{
            g.blit(TEXTURE,x,y,0f,0f,width,7,184,14);
            if(filled>0)g.blit(TEXTURE,x+1,y+1,1f,8f,filled,5,184,14);
        }finally{
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f,1f,1f,1f);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
        String gain=earned.round(new java.math.MathContext(5)).stripTrailingZeros().toPlainString();
        String title=mc.font.plainSubstrByWidth("MXP "+level+"  +"+gain,width);
        g.drawString(mc.font,title,x+(width-mc.font.width(title))/2,y-11,alpha(0xe6cbff,a),true);
    }
}
