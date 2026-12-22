package com.leonard.animecraft.client;

import com.leonard.animecraft.client.gear.GearInput;
import com.leonard.animecraft.entity.ModEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class AnimecraftClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        GearInput.initialize();
        EntityRenderers.register(ModEntityTypes.KUNAI, ThrownItemRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.SHADOW_CLONE, ModModelLayers::createShadowCloneLayer);
        EntityRenderers.register(ModEntityTypes.SHADOW_CLONE, ShadowCloneRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.SUSANOO, ModModelLayers::createSusanooLayer);
        EntityRenderers.register(ModEntityTypes.SUSANOO, SusanooRenderer::new);

        EntityRenderers.register(ModEntityTypes.SUSANOO_ARROW, ThrownItemRenderer::new);

        EntityRenderers.register(ModEntityTypes.WIND_BLADE_BOMB, ThrownItemRenderer::new);

        EntityRenderers.register(ModEntityTypes.SPIRIT_BOMB, ThrownItemRenderer::new);
    }
}