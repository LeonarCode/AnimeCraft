package com.leonard.animecraft.client;

import com.leonard.animecraft.Animecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

public final class ModModelLayers {
    public static final ModelLayerLocation SHADOW_CLONE =
            new ModelLayerLocation(Animecraft.id("shadow_clone"), "main");

    public static final ModelLayerLocation SUSANOO =
            new ModelLayerLocation(Animecraft.id("susanoo"), "main");

    public static final ModelLayerLocation VERTICAL_GEAR =
            new ModelLayerLocation(Animecraft.id("vertical_gear"), "main");

    public static final ModelLayerLocation SHINOBI =
            new ModelLayerLocation(Animecraft.id("shinobi"), "main");

    public static final ModelLayerLocation NIGHT_DEMON =
            new ModelLayerLocation(Animecraft.id("night_demon"), "main");

    public static final ModelLayerLocation MASK_WRAITH =
            new ModelLayerLocation(Animecraft.id("mask_wraith"), "main");

    public static final ModelLayerLocation STONEHIDE_TITAN =
            new ModelLayerLocation(Animecraft.id("stonehide_titan"), "main");

    public static final ModelLayerLocation SHIFTED_TITAN =
            new ModelLayerLocation(Animecraft.id("shifted_titan"), "main");

    public static final ModelLayerLocation SKY_CORPS =
            new ModelLayerLocation(Animecraft.id("sky_corps"), "main");

    public static final ModelLayerLocation GUILD_MAGE =
            new ModelLayerLocation(Animecraft.id("guild_mage"), "main");

    public static final ModelLayerLocation PALE_EMPRESS =
            new ModelLayerLocation(Animecraft.id("pale_empress"), "main");

    private ModModelLayers() {
    }

    public static LayerDefinition createShadowCloneLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        return LayerDefinition.create(mesh, 64, 64);
    }
}
