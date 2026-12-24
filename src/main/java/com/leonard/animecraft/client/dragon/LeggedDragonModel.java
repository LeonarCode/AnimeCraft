package com.leonard.animecraft.client.dragon;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;

import java.util.ArrayList;
import java.util.List;

import static com.leonard.animecraft.client.dragon.Skin.BELLY;
import static com.leonard.animecraft.client.dragon.Skin.GLOW;
import static com.leonard.animecraft.client.dragon.Skin.HORN;
import static com.leonard.animecraft.client.dragon.Skin.MANE;
import static com.leonard.animecraft.client.dragon.Skin.MEMBRANE;
import static com.leonard.animecraft.client.dragon.Skin.SCALE;
import static com.leonard.animecraft.client.dragon.Skin.cubes;

/** Mga dragon na may paa: Fire (wyvern), Ice, Lightning at Earth. Ang bilang ng paa at pakpak ay galing sa layer. */
public class LeggedDragonModel extends DragonModel {
    private record Wing(ModelPart shoulder, ModelPart elbow, int side, int pair) {
    }

    private record Leg(ModelPart thigh, ModelPart shin, boolean front, int phase) {
    }

    private final ModelPart body;
    private final ModelPart[] neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] tail;
    private final List<Wing> wings = new ArrayList<>();
    private final List<Leg> legs = new ArrayList<>();
    private final float flapSpeed;

    public LeggedDragonModel(ModelPart root, float flapSpeed) {
        super(root);
        this.flapSpeed = flapSpeed;
        body = root.getChild("body");
        neck = chain(body, "neck");
        head = neck[neck.length - 1].getChild("head");
        jaw = head.getChild("jaw");
        tail = chain(body, "tail");
        for (int pair = 0; pair < 2; pair++) {
            for (int side = -1; side <= 1; side += 2) {
                if (body.hasChild("wing" + pair + side)) {
                    ModelPart shoulder = body.getChild("wing" + pair + side);
                    wings.add(new Wing(shoulder, shoulder.getChild("elbow"), side, pair));
                }
                if (body.hasChild("leg" + pair + side)) {
                    ModelPart thigh = body.getChild("leg" + pair + side);
                    legs.add(new Leg(thigh, thigh.getChild("shin"), pair == 0, pair + (side + 1) / 2));
                }
            }
        }
    }

    // --- Hugis ---

    private static PartDefinition neck(PartDefinition body, double[] bends, double size, double length, double y, double z, Skin spike) {
        PartDefinition parent = body;
        for (int i = 0; i < bends.length; i++) {
            double w = size - i * 0.45;
            Skin.Cubes cubes = cubes().add(SCALE, -w / 2, -w / 2, -length, w, w, length + 1.2)
                    .add(BELLY, -w * 0.38, w / 2 - 0.4, -length, w * 0.76, 0.9, length);
            if (spike != null) {
                cubes.add(spike, -0.6, -w / 2 - 2, -length * 0.7, 1.2, 2.2, length * 0.5);
            }
            parent = part(parent, "neck" + i, cubes, 0, i == 0 ? y : 0, i == 0 ? z : -length, bends[i], 0, 0);
        }
        return parent;
    }

    private static void leg(PartDefinition body, int pair, double x, double y, double z, double thick, double thigh, double shin, Skin claw) {
        for (int side = -1; side <= 1; side += 2) {
            double t = thick / 2;
            PartDefinition upper = part(body, "leg" + pair + side, cubes()
                    .add(SCALE, -t, -2, -t * 1.3, thick, thigh + 2, thick * 1.3), side * x, y, z);
            double s = thick * 0.36;
            Skin.Cubes lower = cubes().add(SCALE, -s, -1, -s, s * 2, shin, s * 2)
                    .add(SCALE, -t * 0.95, shin - 2, -t * 1.6, thick * 0.95, 2, thick * 1.2);
            for (int i = -1; i <= 1; i++) {
                lower.add(claw, i * t * 0.62 - 0.5, shin - 1.3, -t * 1.6 - 1.8, 1, 1.3, 2.2);
            }
            part(upper, "shin", lower, 0, thigh, 0);
        }
    }

    public static LayerDefinition createFire() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = part(mesh.getRoot(), "body", cubes()
                .add(SCALE, -6, -6, -10, 12, 11, 13).add(SCALE, -5, -5, 2, 10, 9, 10)
                .add(BELLY, -4.5, 4.2, -9, 9, 1.4, 20)
                .add(HORN, -0.8, -9, -8, 1.6, 3.5, 3).add(HORN, -0.8, -9.5, -2, 1.6, 4, 3)
                .add(HORN, -0.8, -8, 4, 1.6, 3.5, 3), 0, 8, 0);
        PartDefinition head = head(neck(body, new double[]{-0.75, -0.25, 0.3, 0.4}, 6.6, 6, -2, -9, HORN), 7.6, 8, 0, -5.5);
        for (int side = -1; side <= 1; side += 2) { // dalawang mahabang sungay na paatras
            PartDefinition horn = part(head, "horn" + side, cubes().add(HORN, -1.1, -1.1, 0, 2.2, 2.2, 6), side * 2.6, -3.4, -0.5, 0.45, side * 0.25, 0);
            part(horn, "tip", cubes().add(HORN, -0.7, -0.7, 0, 1.4, 1.4, 6), 0, 0, 5.6, -0.35, 0, 0);
            part(head, "cheek" + side, cubes().add(HORN, -0.5, -0.5, 0, 1, 1, 4.5), side * 3.6, 0.6, -1, -0.1, side * 0.5, 0);
        }
        PartDefinition tip = tail(body, 7, 8, 7.4, 2, -0.5, 11, HORN);
        part(tip, "spade", cubes().add(HORN, -0.6, -0.6, 0, 1.2, 1.2, 9).add(MEMBRANE, -4, -0.2, 2, 8, 0.4, 5), 0, 0, 7.5);
        leg(body, 1, 4.8, 3, 6, 5, 7, 8, HORN);
        for (int side = -1; side <= 1; side += 2) { // malalapad na pakpak na may apat na daliri
            PartDefinition shoulder = part(body, "wing0" + side, strip(cubes()
                    .add(SCALE, side < 0 ? -17 : 0, -1.3, -1.5, 17, 2.6, 3), side, 0, 17, 17, 2), side * 5.5, -5, -5);
            Skin.Cubes hand = cubes().add(SCALE, side < 0 ? -26 : 0, -0.9, -1, 26, 1.8, 2)
                    .add(HORN, side < 0 ? -1 : -0.6, -1, -4, 1.6, 1.6, 4); // kuko sa siko
            double[] lengths = {20, 17.5, 14, 9};
            for (int i = 0; i < lengths.length; i++) {
                strip(hand, side, i * 6.5, 6.5, lengths[i], 1);
                hand.add(HORN, side * (i * 6.5 + 6) - 0.4, -0.5, 0.5, 0.8, 0.9, lengths[i] + 1.2);
            }
            part(shoulder, "elbow", hand, side * 16.6, 0, 0);
        }
        return layer(mesh);
    }

    /** Manipis na balat ng pakpak mula sa buto patungo sa likod. */
    private static Skin.Cubes strip(Skin.Cubes cubes, int side, double from, double width, double length, double z) {
        return cubes.add(MEMBRANE, side < 0 ? -from - width : from, -0.15, z, width, 0.3, length);
    }

    public static LayerDefinition createIce() {
        MeshDefinition mesh = new MeshDefinition();
        Skin.Cubes trunk = cubes().add(SCALE, -6, -5.5, -11, 12, 11, 13).add(SCALE, -5, -4.5, 1, 10, 9.5, 11)
                .add(BELLY, -4.5, 4.7, -10, 9, 1.4, 21);
        PartDefinition body = part(mesh.getRoot(), "body", trunk, 0, 8.5, 0);
        for (int i = 0; i < 5; i++) { // hanay ng kristal sa likod
            double h = 6 - Math.abs(i - 1.5) * 1.2;
            part(body, "crystal" + i, cubes().add(HORN, -1.2, -h, -1.2, 2.4, h, 2.4).add(GLOW, -0.6, -h - 1.5, -0.6, 1.2, 2, 1.2),
                    (i % 2 == 0 ? 1 : -1) * 0.8, -4.8, -8 + i * 4.5, -0.45, 0.6, (i % 2 == 0 ? 1 : -1) * 0.18);
        }
        PartDefinition head = head(neck(body, new double[]{-0.85, -0.35, 0.35, 0.55}, 6, 6, -2, -10, HORN), 7, 6.5, 0, -5.5);
        for (int i = -2; i <= 2; i++) { // koronang yelo
            double h = 8 - Math.abs(i) * 1.6;
            part(head, "crown" + i, cubes().add(HORN, -0.8, -h, -0.8, 1.6, h, 1.6).add(GLOW, -0.4, -h - 1.4, -0.4, 0.8, 1.8, 0.8),
                    i * 1.7, -3.6, -0.5 - Math.abs(i) * 0.4, -0.55, 0, i * 0.3);
        }
        for (int side = -1; side <= 1; side += 2) {
            part(head, "fringe" + side, cubes().add(MANE, -0.3, -2.5, 0, 0.6, 5, 5), side * 3.6, -1, -1, 0, side * 0.6, 0);
        }
        PartDefinition tip = tail(body, 7, 7.5, 7, 2.2, -0.5, 11, HORN);
        for (int i = -1; i <= 1; i++) {
            part(tip, "shard" + i, cubes().add(HORN, -0.9, -0.9, 0, 1.8, 1.8, 9 - Math.abs(i) * 2.5), 0, 0, 6, 0, i * 0.5, 0.8);
        }
        leg(body, 0, 5, 2.5, -7, 4.8, 6.5, 8, HORN);
        leg(body, 1, 4.8, 2.5, 7, 5.2, 6.5, 8, HORN);
        for (int side = -1; side <= 1; side += 2) { // pakpak na gawa sa mahahabang kristal
            Skin.Cubes arm = cubes().add(SCALE, side < 0 ? -14 : 0, -1.2, -1.4, 14, 2.4, 2.8);
            for (int i = 0; i < 3; i++) {
                arm.add(MEMBRANE, side * (2.5 + i * 4.4) - 1.8, -0.25, 1, 3.6, 0.5, 9 + i * 2.5);
            }
            PartDefinition shoulder = part(body, "wing0" + side, arm, side * 5, -4.5, -6);
            PartDefinition elbow = part(shoulder, "elbow", cubes().add(HORN, side < 0 ? -9 : 0, -1, -1.2, 9, 2, 2.4), side * 13.6, 0, 0);
            for (int i = 0; i < 6; i++) {
                double length = 24 - Math.abs(i - 1.5) * 2.6;
                part(elbow, "feather" + i, cubes().add(MEMBRANE, -1.6, -0.25, 0, 3.2, 0.5, length)
                                .add(GLOW, -0.3, -0.35, 1, 0.6, 0.7, length - 2),
                        side * (8.6 - i * 1.4), 0, 0.4, 0, side * (1.35 - i * 0.25), 0);
            }
        }
        return layer(mesh);
    }

    public static LayerDefinition createLightning() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = part(mesh.getRoot(), "body", cubes()
                .add(SCALE, -4, -4.5, -10, 8, 8.5, 11).add(SCALE, -3.2, -3.5, 0, 6.4, 7, 12)
                .add(BELLY, -3, 3.3, -9, 6, 1.2, 19)
                .add(GLOW, -4.3, -1.5, -8, 8.6, 1, 7).add(GLOW, -3.5, -1, 2, 7, 1, 7), 0, 10, 0);
        PartDefinition head = head(neck(body, new double[]{-0.6, -0.2, 0.2, 0.35}, 4.8, 6.4, -1.5, -9, GLOW), 5.6, 9, 0, -6);
        for (int side = -1; side <= 1; side += 2) { // sungay na paliko-liko gaya ng kidlat
            PartDefinition horn = part(head, "horn" + side, cubes().add(HORN, -0.8, -0.8, 0, 1.6, 1.6, 6), side * 2, -3.2, -1, 0.9, side * 0.3, 0);
            PartDefinition middle = part(horn, "middle", cubes().add(GLOW, -0.65, -0.65, 0, 1.3, 1.3, 5), 0, 0, 5.6, -1.1, 0, 0);
            part(middle, "tip", cubes().add(GLOW, -0.45, -0.45, 0, 0.9, 0.9, 6), 0, 0, 4.6, 1.1, 0, 0);
            part(head, "blade" + side, cubes().add(MEMBRANE, -0.2, -1.5, 0, 0.4, 3, 7), side * 2.8, -1, -1, 0.1, side * 0.35, 0);
        }
        PartDefinition parent = body;
        for (int i = 0; i < 8; i++) { // buntot na zigzag
            double w = 5.2 - i * 0.5;
            Skin.Cubes cubes = cubes().add(SCALE, -w / 2, -w / 2, -0.8, w, w, 8.2).add(GLOW, -w / 2 - 0.2, -0.4, 0.5, w + 0.4, 0.8, 5);
            parent = part(parent, "tail" + i, cubes, 0, 0, i == 0 ? 11 : 7);
        }
        part(parent, "bolt", cubes().add(GLOW, -0.4, -3, 0, 0.8, 6, 4).add(GLOW, -0.4, -1.5, 4, 0.8, 3, 5), 0, 0, 6.5);
        leg(body, 0, 3.4, 2, -7, 3.2, 5.5, 7.5, HORN);
        leg(body, 1, 3.2, 2, 7, 3.6, 5.5, 7.5, HORN);
        for (int pair = 0; pair < 2; pair++) { // dalawang pares ng matatalim na pakpak
            double size = pair == 0 ? 1 : 0.72;
            for (int side = -1; side <= 1; side += 2) {
                Skin.Cubes arm = strip(cubes().add(SCALE, side < 0 ? -13 * size : 0, -0.9, -1.1, 13 * size, 1.8, 2.2), side, 0, 13 * size, 9 * size, 1);
                PartDefinition shoulder = part(body, "wing" + pair + side, arm, side * 3.5, -3.8, pair == 0 ? -6 : 3);
                Skin.Cubes hand = cubes().add(SCALE, side < 0 ? -22 * size : 0, -0.6, -0.8, 22 * size, 1.2, 1.6)
                        .add(GLOW, side < 0 ? -22 * size : 0, -0.75, -1.1, 22 * size, 0.5, 0.6);
                double[] lengths = {11, 14, 9, 11, 5};
                for (int i = 0; i < lengths.length; i++) {
                    strip(hand, side, i * 4.4 * size, 4.4 * size, lengths[i] * size, 0.8);
                }
                part(shoulder, "elbow", hand, side * 12.7 * size, 0, 0);
            }
        }
        return layer(mesh);
    }

    public static LayerDefinition createEarth() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = part(mesh.getRoot(), "body", cubes()
                .add(SCALE, -9, -6, -13, 18, 13, 14).add(SCALE, -8, -5.5, 0, 16, 12, 13)
                .add(BELLY, -7, 6.3, -12, 14, 1.4, 24)
                .add(HORN, -9.5, -8.5, -11, 19, 5, 11).add(HORN, -8.5, -8, 1, 17, 5, 10)
                .add(MANE, -7, -9.2, -9, 9, 1.2, 7).add(MANE, -1, -8.8, 3, 8, 1.2, 6), 0, 10, 0);
        double[][] rocks = {{-4, -8, -7, 5, 8}, {4, -8, -4, 4, 6}, {0, -7.5, 1, 6, 9}, {-5, -7, 6, 4, 5}, {4, -7, 8, 4, 6}};
        for (int i = 0; i < rocks.length; i++) { // mga tipak at kristal na nakausli sa likod
            double[] r = rocks[i];
            part(body, "rock" + i, cubes().add(HORN, -r[3] / 2, -r[4], -r[3] / 2, r[3], r[4], r[3])
                            .add(GLOW, r[3] * 0.1, -r[4] - 2, -r[3] * 0.1, 1.4, 4, 1.4),
                    r[0], r[1], r[2], -0.25, 0.5 * i, (r[0] < 0 ? -1 : 1) * 0.22);
        }
        PartDefinition head = head(neck(body, new double[]{-0.15, 0.1}, 9, 5, 0, -12, null), 10.5, 6.5, 0, -4.5);
        head.addOrReplaceChild("plate", cubes().add(HORN, -5.8, -6, -6, 11.6, 3, 7.5).builder, net.minecraft.client.model.geom.PartPose.ZERO);
        part(head, "nose", cubes().add(HORN, -1.3, -6, -1.3, 2.6, 6, 2.6), 0, -1.5, -11, 0.5, 0, 0);
        for (int side = -1; side <= 1; side += 2) { // sungay na pansuwag
            PartDefinition horn = part(head, "horn" + side, cubes().add(HORN, -1.5, -1.5, -7, 3, 3, 8), side * 5.5, -3, -3, 0.15, side * -0.5, 0);
            part(horn, "tip", cubes().add(HORN, -0.9, -0.9, -6, 1.8, 1.8, 6.4), 0, 0, -6.6, -0.55, side * 0.5, 0);
        }
        PartDefinition tip = tail(body, 5, 7, 9.5, 4.5, -0.5, 12, HORN);
        part(tip, "club", cubes().add(HORN, -5, -4, 0, 10, 8, 9).add(GLOW, -5.4, -1, 3, 10.8, 1.2, 2), 0, 0, 6);
        leg(body, 0, 8, 2, -8.5, 7, 5, 7, HORN);
        leg(body, 1, 7.5, 2, 8, 7.4, 5, 7, HORN);
        return layer(mesh);
    }

    // --- Galaw ---

    @Override
    public void setupAnim(DragonRenderState state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float rest = state.rest;
        float air = wings.isEmpty() ? 0 : 1 - rest;
        float breath = Mth.sin(age * 0.06F);
        float beat = age * flapSpeed;
        float charge = state.attack == Attack.NONE ? 0 : Mth.clamp(state.attackTime / ElementalDragonEntity.WINDUP, 0, 1);
        boolean dive = state.attack == Attack.RUSH && state.attackTime > ElementalDragonEntity.WINDUP;

        body.xRot = state.pitch * Mth.DEG_TO_RAD * 0.7F * air;
        body.zRot = state.roll * Mth.DEG_TO_RAD * air;
        body.y += breath * 0.3F + Mth.sin(beat + 1.4F) * 1.4F * air;

        // Hinahati ng leeg ang paglingon; binabawi nito ang pagyuko ng katawan para nakatingin pa rin sa harap.
        float yaw = Mth.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD;
        float look = Mth.clamp(state.xRot, -60, 75) * Mth.DEG_TO_RAD;
        float slope = 0;
        for (ModelPart part : neck) {
            slope += part.xRot / neck.length;
        }
        for (int i = 0; i < neck.length; i++) {
            if (!wings.isEmpty()) { // nakaunat pasulong kapag may sakay, para hindi matakpan ang tingin
                neck[i].xRot = Mth.lerp(state.carry, neck[i].xRot, slope + 0.05F);
            }
            neck[i].yRot += yaw * 0.6F / neck.length + Mth.sin(age * 0.05F - i) * 0.03F;
            neck[i].xRot += look * 0.35F / neck.length + Mth.sin(age * 0.06F - i * 0.7F) * 0.03F - body.xRot * 0.5F / neck.length;
        }
        if (!wings.isEmpty()) {
            head.xRot -= 0.2F * state.carry; // tuwid pa rin ang tingin ng dragon
        }
        head.yRot += yaw * 0.4F;
        head.xRot += look * 0.6F - body.xRot * 0.5F;
        jaw.xRot += state.jaw;

        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.cos(age * 0.07F - i * 0.55F) * (0.09F + 0.05F * air) + state.bendYaw[Math.min(i, 5)] * 0.5F;
            tail[i].xRot += Mth.sin(age * 0.06F - i * 0.5F) * 0.05F - (i < 3 ? 0.1F * rest : -0.05F * rest);
            if (wings.size() == 4) { // zigzag ng Lightning
                float zig = (i % 2 == 0 ? 0.75F : -0.75F) * (i == 0 ? 0.5F : 1);
                tail[i].xRot += zig * 0.8F;
                tail[i].yRot += zig * 0.45F;
            }
        }

        for (Wing wing : wings) {
            float phase = beat - wing.pair * 0.9F;
            float up = Mth.sin(phase) * 0.75F + 0.15F;
            float tip = Mth.sin(phase - 0.9F) * 0.55F - 0.1F;
            if (dive) { // nakatiklop paatras habang sumusugod
                up = 0.35F;
                tip = -0.5F;
                wing.shoulder.yRot -= wing.side * 0.75F;
                wing.elbow.yRot -= wing.side * 0.35F;
            }
            up = Mth.lerp(rest, up, 1.0F + breath * 0.03F - wing.pair * 0.25F);
            tip = Mth.lerp(rest, tip, -2.3F);
            wing.shoulder.zRot = -wing.side * up;
            wing.elbow.zRot = -wing.side * tip;
            wing.shoulder.yRot -= wing.side * 0.45F * rest;
        }

        float walk = Math.min(state.walkAnimationSpeed, 1) * (1 - air);
        boolean slam = wings.isEmpty() && state.attack == Attack.SUMMON;
        float rear = slam ? state.attackTime < ElementalDragonEntity.WINDUP ? Mth.sin(charge * Mth.HALF_PI)
                : Math.max(0, 1 - (state.attackTime - ElementalDragonEntity.WINDUP) / 3) : 0;
        for (Leg leg : legs) {
            float swing = Mth.cos(state.walkAnimationPos * 0.4F + leg.phase * Mth.PI) * walk;
            leg.thigh.xRot = Mth.lerp(air, swing * 0.6F + (leg.front ? 0.1F : -0.15F), leg.front ? 0.7F : 1.1F);
            leg.shin.xRot = Mth.lerp(air, Math.max(0, -swing) * 0.5F + (leg.front ? -0.1F : 0.15F), leg.front ? 0.9F : 0.5F);
            if (dive && air > 0 && !leg.front) { // nakausli ang kuko
                leg.thigh.xRot = -0.9F;
                leg.shin.xRot = 0.3F;
            }
            leg.thigh.xRot -= rear * (leg.front ? 0.9F : -0.55F);
        }
        body.xRot -= rear * 0.55F;
        body.y -= rear * 4;
        if (wings.isEmpty() && state.attack == Attack.RUSH) { // nakayuko ang sungay
            body.xRot += charge * 0.1F;
            head.xRot += charge * 0.45F;
        }
        if (state.sitting && rest > 0.5F) { // nakahiga
            for (Leg leg : legs) {
                leg.thigh.xRot = leg.front ? -1.2F : -1.0F;
                leg.shin.xRot = leg.front ? 0.2F : 1.6F;
            }
            body.y += 5.5F;
        }
    }
}
