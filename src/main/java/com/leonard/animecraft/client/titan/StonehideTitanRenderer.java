package com.leonard.animecraft.client.titan;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.client.monster.GlowLayer;
import com.leonard.animecraft.entity.StonehideTitanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class StonehideTitanRenderer extends MobRenderer<StonehideTitanEntity, StonehideTitanRenderState, StonehideTitanModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/stonehide_titan.png");

    public StonehideTitanRenderer(EntityRendererProvider.Context context) {
        super(context, new StonehideTitanModel(context.bakeLayer(ModModelLayers.STONEHIDE_TITAN)), 2.0F);
        addLayer(new GlowLayer<>(this, Animecraft.id("textures/entity/stonehide_titan_glow.png")));
    }

    @Override
    public StonehideTitanRenderState createRenderState() {
        return new StonehideTitanRenderState();
    }

    @Override
    public void extractRenderState(StonehideTitanEntity titan, StonehideTitanRenderState state, float partialTick) {
        super.extractRenderState(titan, state, partialTick);
        state.stomp = titan.stomp(partialTick);
        state.swing = titan.getSwingAnimation(partialTick);
    }

    @Override
    protected void scale(StonehideTitanRenderState state, PoseStack poseStack) {
        float scale = 8.5F / StonehideTitanModel.HEIGHT; // katapat ng hitbox
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public Identifier getTextureLocation(StonehideTitanRenderState state) {
        return TEXTURE;
    }
}
