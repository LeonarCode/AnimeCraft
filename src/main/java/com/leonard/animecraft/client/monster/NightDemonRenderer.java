package com.leonard.animecraft.client.monster;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.entity.NightDemonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

public class NightDemonRenderer extends HumanoidMobRenderer<NightDemonEntity, HumanoidRenderState, NightDemonModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/night_demon.png");

    public NightDemonRenderer(EntityRendererProvider.Context context) {
        super(context, new NightDemonModel(context.bakeLayer(ModModelLayers.NIGHT_DEMON)), 0.5F);
        addLayer(new GlowLayer<>(this, Animecraft.id("textures/entity/night_demon_glow.png")));
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return TEXTURE;
    }
}
