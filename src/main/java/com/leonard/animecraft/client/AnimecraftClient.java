package com.leonard.animecraft.client;

import com.leonard.animecraft.client.gear.CableRenderer;
import com.leonard.animecraft.client.gear.GearInput;
import com.leonard.animecraft.client.gear.GearLayer;
import com.leonard.animecraft.client.gear.GearVisuals;
import com.leonard.animecraft.client.gear.SpeedLines;
import com.leonard.animecraft.client.susanoo.SusanooArrowRenderer;
import com.leonard.animecraft.client.susanoo.SusanooModel;
import com.leonard.animecraft.client.susanoo.SusanooRenderer;
import com.leonard.animecraft.client.susanoo.SusanooVfx;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import com.leonard.animecraft.entity.ModEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class AnimecraftClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        SpiritBombDarkness.initialize();
        MoonDreamSky.initialize();
        GearInput.initialize();
        GearVisuals.initialize();
        CableRenderer.initialize();
        SpeedLines.initialize();
        SusanooVfx.initialize();
        ModelLayerRegistry.registerModelLayer(ModModelLayers.VERTICAL_GEAR, GearLayer::createLayer);
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                helper.register(new GearLayer(avatarRenderer, context.getModelSet()));
            }
        });
        EntityRenderers.register(ModEntityTypes.KUNAI, ThrownItemRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.SHADOW_CLONE, ModModelLayers::createShadowCloneLayer);
        EntityRenderers.register(ModEntityTypes.SHADOW_CLONE, ShadowCloneRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.SUSANOO, SusanooModel::createLayer);
        EntityRenderers.register(ModEntityTypes.SUSANOO, SusanooRenderer::new);

        EntityRenderers.register(ModEntityTypes.SUSANOO_ARROW, SusanooArrowRenderer::new);

        EntityRenderers.register(ModEntityTypes.WIND_BLADE_BOMB, ThrownItemRenderer::new);

        EntityRenderers.register(ModEntityTypes.SPIRIT_BOMB, ThrownItemRenderer::new);
    }
}