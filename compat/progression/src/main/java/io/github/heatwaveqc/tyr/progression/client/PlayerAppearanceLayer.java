package io.github.heatwaveqc.tyr.progression.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Original block-model geometry; vanilla texture and the player's existing skin.
 * No external assets, no hitbox changes, no changes to shared model parts. */
@EventBusSubscriber(modid="tyr_progression",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class PlayerAppearanceLayer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation HORN_TEXTURE=ResourceLocation.fromNamespaceAndPath("minecraft","textures/block/obsidian.png");
    private final ModelPart horns,torso;
    private PlayerAppearanceLayer(PlayerRenderer parent){
        super(parent);
        MeshDefinition h=new MeshDefinition();
        h.getRoot().addOrReplaceChild("horns",CubeListBuilder.create()
            .texOffs(0,0).addBox(-5,-10,-1,3,3,3)
            .texOffs(0,0).addBox(-6,-13,0,2,4,2)
            .texOffs(0,0).addBox(2,-10,-1,3,3,3)
            .texOffs(0,0).addBox(4,-13,0,2,4,2),PartPose.ZERO);
        horns=LayerDefinition.create(h,16,16).bakeRoot().getChild("horns");
        MeshDefinition t=new MeshDefinition();
        t.getRoot().addOrReplaceChild("torso",CubeListBuilder.create()
            .texOffs(20,20).addBox(-3.5f,2,-3.3f,3,3,2)
            .texOffs(24,20).addBox(0.5f,2,-3.3f,3,3,2),PartPose.ZERO);
        torso=LayerDefinition.create(t,64,64).bakeRoot().getChild("torso");
    }
    @SubscribeEvent public static void addLayers(EntityRenderersEvent.AddLayers event){
        for(var skin:event.getSkins()){
            var renderer=event.getSkin(skin);
            if(renderer instanceof PlayerRenderer p)p.addLayer(new PlayerAppearanceLayer(p));
        }
    }
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,
        float swing,float amount,float partial,float age,float yaw,float pitch){
        int flags=ClientAppearance.flags(p);
        if(flags==0||p.isInvisible()||p.isSpectator())return;
        var model=getParentModel();
        if((flags&1)!=0&&model.head.visible){
            pose.pushPose();model.head.translateAndRotate(pose);
            horns.render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(HORN_TEXTURE)),light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        // Native chest armor retains its original silhouette; don't clip through it.
        if((flags&2)!=0&&model.body.visible&&p.getItemBySlot(EquipmentSlot.CHEST).isEmpty()){
            pose.pushPose();model.body.translateAndRotate(pose);
            torso.render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture())),light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
