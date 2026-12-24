package com.leonard.animecraft.client.dragon;

import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

import static com.leonard.animecraft.client.dragon.Skin.BELLY;
import static com.leonard.animecraft.client.dragon.Skin.GLOW;
import static com.leonard.animecraft.client.dragon.Skin.HORN;
import static com.leonard.animecraft.client.dragon.Skin.MANE;
import static com.leonard.animecraft.client.dragon.Skin.MEMBRANE;
import static com.leonard.animecraft.client.dragon.Skin.SCALE;
import static com.leonard.animecraft.client.dragon.Skin.cubes;

/** Mahahabang dragon na sumusunod ang katawan sa dinaanan ng ulo: Wind (gaya ni Shenron) at Water. */
public class SerpentDragonModel extends DragonModel {
    private static final int WIND_SEGMENTS = 22;
    private static final int WATER_SEGMENTS = 18;

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] spine;
    private final List<ModelPart[]> whiskers = new ArrayList<>();
    private final List<ModelPart> limbs = new ArrayList<>();
    private final boolean swims;

    public SerpentDragonModel(ModelPart root, boolean swims) {
        super(root);
        this.swims = swims;
        ModelPart front = root.getChild("front");
        head = front.getChild("head");
        jaw = head.getChild("jaw");
        spine = chain(front, "tail");
        for (int side = -1; side <= 1; side += 2) {
            if (head.hasChild("whisker" + side + "_0")) {
                whiskers.add(chain(head, "whisker" + side + "_"));
            }
            for (ModelPart part : spine) {
                if (part.hasChild("limb" + side)) {
                    limbs.add(part.getChild("limb" + side));
                }
            }
        }
    }

    /** Halos pantay ang kapal sa gitna, saka lumiliit sa buntot. */
    private static double width(double t, double size) {
        return size * (t < 0.15 ? 0.82 + t * 1.2 : t < 0.55 ? 1 : 1 - (t - 0.55) / 0.45 * 0.78);
    }

    public static LayerDefinition createWind() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition front = part(mesh.getRoot(), "front", cubes(), 0, 13, -10);
        PartDefinition head = head(front, 8.4, 9.5, -1, 0);
        for (int side = -1; side <= 1; side += 2) {
            // Sungay ng usa na may sanga.
            PartDefinition antler = part(head, "antler" + side, cubes().add(HORN, -0.7, -0.7, 0, 1.4, 1.4, 7), side * 2.4, -3.6, -1, 0.75, side * 0.35, 0);
            part(antler, "branch", cubes().add(HORN, -0.5, -0.5, 0, 1, 1, 4.5), 0, 0, 3, 0.8, side * 0.4, 0);
            part(antler, "tip", cubes().add(HORN, -0.55, -0.55, 0, 1.1, 1.1, 6), 0, 0, 6.6, -0.4, side * 0.2, 0);
            PartDefinition whisker = head;
            for (int i = 0; i < 6; i++) {
                double w = 0.8 - i * 0.09;
                whisker = part(whisker, "whisker" + side + "_" + i, cubes().add(MANE, -w / 2, -w / 2, 0, w, w, 5.4),
                        i == 0 ? side * 2.6 : 0, i == 0 ? 0.4 : 0, i == 0 ? -15 : 5.2, 0, i == 0 ? side * 0.95 : side * -0.1, 0);
            }
            part(head, "cheek" + side, cubes().add(MANE, -0.4, -3, 0, 0.8, 7, 7), side * 4, 0, -2, 0, side * 0.55, 0);
        }
        part(head, "crest", cubes().add(MANE, -3, -2, 0, 6, 3, 8), 0, -3.5, -1, 0.35, 0, 0);
        part(head.getChild("jaw"), "beard", cubes().add(MANE, -1.4, 0, -1, 2.8, 7, 2.4), 0, 1.6, -11, 0.45, 0, 0);
        PartDefinition parent = front;
        for (int i = 0; i < WIND_SEGMENTS; i++) {
            double w = width((double) i / (WIND_SEGMENTS - 1), 7.6);
            double mane = i < 3 ? 3.6 : 2.3 * w / 7.6 + 0.6;
            parent = part(parent, "tail" + i, cubes().add(SCALE, -w / 2, -w / 2, -0.8, w, w, 8.2)
                    .add(BELLY, -w * 0.36, w / 2 - 0.5, -0.4, w * 0.72, 1.1, 7.6)
                    .add(MANE, -w * 0.14, -w / 2 - mane, 0, w * 0.28, mane + 0.4, 5.8), 0, 0, i == 0 ? 0 : 7);
            if (i == 4 || i == 12) {
                for (int side = -1; side <= 1; side += 2) {
                    PartDefinition limb = part(parent, "limb" + side, cubes().add(SCALE, -1.3, -1, -1.3, 2.6, 7, 2.6)
                            .add(MANE, -0.4, 0, 1, 0.8, 5, 3), side * 3.4, 1.5, 3, 0.5, 0, side * -0.55);
                    PartDefinition hand = part(limb, "hand", cubes().add(SCALE, -1, -0.6, -1, 2, 5.5, 2), 0, 5.6, 0, -1.1, 0, 0);
                    for (int c = -1; c <= 1; c++) {
                        part(hand, "claw" + c, cubes().add(HORN, -0.45, 0, -0.45, 0.9, 3, 0.9), c * 0.9, 4.6, 0, -0.4, 0, c * -0.35);
                    }
                }
            }
        }
        part(parent, "tuft", cubes().add(MANE, -0.6, -3.5, 0, 1.2, 7, 10), 0, 0, 5);
        return layer(mesh);
    }

    public static LayerDefinition createWater() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition front = part(mesh.getRoot(), "front", cubes(), 0, 15, -8);
        PartDefinition head = head(front, 8, 8, -1, 0);
        part(head, "crest", cubes().add(MEMBRANE, -0.25, -7, 0, 0.5, 7, 10), 0, -3.4, -5, -0.15, 0, 0);
        for (int side = -1; side <= 1; side += 2) { // palikpik sa pisngi
            for (int i = 0; i < 3; i++) {
                part(head, "frill" + side + i, cubes().add(MEMBRANE, -0.2, -1.6, 0, 0.4, 3.2, 9 - i * 1.5).add(HORN, -0.35, -0.35, 0, 0.7, 0.7, 10 - i * 1.5),
                        side * 3.8, -2.6 + i * 2, -1.5, 0.45 - i * 0.45, side * (0.75 + i * 0.1), 0);
            }
        }
        PartDefinition parent = front;
        for (int i = 0; i < WATER_SEGMENTS; i++) {
            double w = width((double) i / (WATER_SEGMENTS - 1), 8.4);
            double fin = 2 + 4.5 * Math.sin(Math.PI * Math.min(1, (i + 1) / 14.0));
            Skin.Cubes cubes = cubes().add(SCALE, -w / 2, -w / 2, -0.8, w, w, 8.2)
                    .add(BELLY, -w * 0.4, w / 2 - 0.5, -0.4, w * 0.8, 1.1, 7.6)
                    .add(MEMBRANE, -0.25, -w / 2 - fin, 0, 0.5, fin + 0.4, 6.6)
                    .add(HORN, -0.4, -w / 2 - fin - 0.8, 0, 0.8, fin + 1, 0.8);
            for (int side = -1; side <= 1; side += 2) {
                cubes.add(GLOW, side * w / 2 - 0.25, -0.8, 2, 0.5, 1.6, 2.6); // mga ilaw sa tagiliran
            }
            parent = part(parent, "tail" + i, cubes, 0, 0, i == 0 ? 0 : 7);
            if (i == 3 || i == 10) {
                double size = i == 3 ? 1 : 0.65;
                for (int side = -1; side <= 1; side += 2) {
                    Skin.Cubes flipper = cubes().add(SCALE, side < 0 ? -13 * size : 0, -0.7, -1, 13 * size, 1.4, 2.2);
                    for (int f = 0; f < 3; f++) {
                        double wide = 4.6 * size;
                        flipper.add(MEMBRANE, side < 0 ? -(f + 1) * wide : f * wide, -0.2, 1, wide, 0.4, (9 - f * 1.8) * size);
                    }
                    part(parent, "limb" + side, flipper, side * 3.6, 1.5, 2, 0.1, side * -0.4, side * 0.3);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) { // buntot na gaya ng balyena
            part(parent, "fluke" + side, cubes().add(MEMBRANE, -2.4, -0.25, 0, 4.8, 0.5, 13).add(HORN, -0.4, -0.5, 0, 0.8, 1, 12),
                    0, 0, 5, 0, side * 0.55, 0);
        }
        return layer(mesh);
    }

    @Override
    public void setupAnim(DragonRenderState state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float strength = state.attack == Attack.RUSH ? 0.5F : 1;
        head.yRot = Mth.clamp(state.yRot, -55, 55) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(state.xRot, -60, 70) * Mth.DEG_TO_RAD;
        jaw.xRot += state.jaw + 0.06F + Mth.sin(age * 0.06F) * 0.03F;
        for (int i = 0; i < spine.length; i++) {
            float wave = Math.min(1, 0.4F + i * 0.15F) * strength;
            spine[i].yRot += state.bendYaw[i] + Mth.cos(age * (swims ? 0.11F : 0.07F) - i * 0.5F) * (swims ? 0.17F : 0.2F) * wave;
            spine[i].xRot += state.bendPitch[i] + Mth.sin(age * 0.06F - i * 0.62F) * (swims ? 0.05F : 0.19F) * wave;
        }
        // Umaarko pataas ang leeg para nakaangat ang ulo.
        spine[0].xRot -= 0.35F;
        spine[1].xRot -= 0.15F;
        spine[3].xRot += 0.3F;
        spine[4].xRot += 0.2F;
        for (int side = 0; side < whiskers.size(); side++) {
            ModelPart[] whisker = whiskers.get(side);
            for (int i = 0; i < whisker.length; i++) {
                whisker[i].xRot += Mth.sin(age * 0.09F - i * 0.7F + side) * 0.2F;
                whisker[i].yRot += Mth.cos(age * 0.07F - i * 0.6F) * 0.14F;
            }
        }
        for (int i = 0; i < limbs.size(); i++) {
            int side = i < limbs.size() / 2 ? -1 : 1;
            float paddle = Mth.sin(age * 0.09F + i * 1.7F);
            if (swims) {
                limbs.get(i).zRot += side * paddle * 0.35F;
            } else {
                limbs.get(i).xRot += paddle * 0.2F;
            }
        }
    }
}
