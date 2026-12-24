package com.leonard.animecraft.client.tenroot;

import com.leonard.animecraft.client.dragon.Skin;
import com.leonard.animecraft.entity.TenrootEntity;
import com.leonard.animecraft.entity.TenrootEntity.Attack;
import com.leonard.animecraft.entity.TenrootEntity.Phase;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import static com.leonard.animecraft.client.dragon.DragonModel.chain;
import static com.leonard.animecraft.client.dragon.DragonModel.part;
import static com.leonard.animecraft.client.dragon.Skin.BELLY;
import static com.leonard.animecraft.client.dragon.Skin.HORN;
import static com.leonard.animecraft.client.dragon.Skin.MANE;
import static com.leonard.animecraft.client.dragon.Skin.MOUTH;
import static com.leonard.animecraft.client.dragon.Skin.SCALE;
import static com.leonard.animecraft.client.dragon.Skin.cubes;

/** Kubang halimaw na ugat: iisang higanteng mata, malapad na bunganga, mahahabang braso at sampung buntot. */
public class TenrootModel extends EntityModel<TenrootRenderState> {
    private static final int TAILS = 10;
    private static final int SEGMENTS = 8;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart upperLid;
    private final ModelPart lowerLid;
    private final ModelPart[] arms = new ModelPart[2];
    private final ModelPart[] legs = new ModelPart[2];
    private final ModelPart[][] tails = new ModelPart[TAILS][];

    public TenrootModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        upperLid = head.getChild("upper_lid");
        lowerLid = head.getChild("lower_lid");
        for (int i = 0; i < 2; i++) {
            arms[i] = body.getChild("arm" + i);
            legs[i] = root.getChild("leg" + i);
        }
        for (int i = 0; i < TAILS; i++) {
            tails[i] = chain(body, "tail" + i + "_");
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = part(root, "body", cubes()
                .add(SCALE, -12, -10, -8, 24, 14, 17).add(SCALE, -9, 3, -6, 18, 9, 14)
                .add(BELLY, -7, 0, -9, 14, 10, 2), 0, 2, 2);
        for (int i = 0; i < 9; i++) { // mga putol na sanga sa likod at balikat
            double x = (i % 3 - 1) * 8 + (i / 3 % 2) * 2;
            double height = 7 + (i * 5 % 7);
            PartDefinition spike = part(body, "spike" + i, cubes().add(HORN, -1.5, -height, -1.5, 3, height, 3)
                    .add(MANE, -2.4, -0.8, -2.4, 4.8, 1.4, 4.8), x, -9.5, -4 + i / 3 * 5, -0.5 - i / 3 * 0.12, 0, x * 0.05);
            part(spike, "twig", cubes().add(HORN, -0.7, -5, -0.7, 1.4, 5, 1.4), 0, -height * 0.6, 0, -0.4, i, 0.8);
        }
        // Ulo: halos buong mukha ay mata, at sa ilalim ang bungangang punô ng pangil.
        PartDefinition head = part(body, "head", cubes()
                .add(SCALE, -11, -14, -13, 22, 17, 15).add(SCALE, -9, -16, -10, 18, 3, 11)
                .add(HORN, -11.6, -3.5, -13.6, 23.2, 2.4, 5), 0, -4, -9);
        head.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(128, 200).addBox(-18, -18, 0, 36, 36, 1),
                PartPose.offset(0, -8.4F, -13.5F).withScale(0.3F));
        Skin.Cubes rim = cubes();
        for (int i = 0; i < 12; i++) { // gulo-gulong gilid ng mata
            double angle = i * Math.PI / 6;
            rim.add(HORN, Math.cos(angle) * 6.6 - 1, Math.sin(angle) * 6.2 - 1, -0.8 - i % 2 * 0.5, 2, 2, 1.8);
        }
        part(head, "rim", rim, 0, -8.4, -13.2);
        part(head, "upper_lid", cubes().add(SCALE, -6.4, 0, -1.1, 12.8, 6.4, 1.6), 0, -14.6, -13.3);
        part(head, "lower_lid", cubes().add(SCALE, -6.4, -6.4, -1, 12.8, 6.4, 1.5), 0, -2.2, -13.3);
        Skin.Cubes upper = cubes();
        Skin.Cubes jaw = cubes().add(SCALE, -10, 0, -12.5, 20, 5, 13).add(MOUTH, -9, -0.4, -11.8, 18, 0.6, 11);
        for (int i = 0; i < 8; i++) {
            double x = -9 + i * 2.35;
            upper.add(BELLY, x, 0, -0.7, 1.4, 2.6 + i % 3 * 0.9, 1.4);
            jaw.add(BELLY, x + 0.8, -2.4 - (i + 1) % 3 * 0.8, -12.3, 1.4, 3 + (i + 1) % 3 * 0.8, 1.4);
        }
        part(head, "teeth", upper, 0, 2.4, -12.2);
        part(head, "jaw", jaw, 0, 3, 0);
        for (int side = -1; side <= 1; side += 2) { // sungay na sanga
            PartDefinition horn = part(head, "horn" + side, cubes().add(HORN, -1.8, -10, -1.8, 3.6, 10, 3.6), side * 8, -15, -4, -0.25, 0, side * 0.6);
            part(horn, "tip", cubes().add(HORN, -1.1, -10, -1.1, 2.2, 10, 2.2), 0, -9.4, 0, -0.3, 0, side * -0.75);
            part(horn, "twig", cubes().add(HORN, -0.8, -7, -0.8, 1.6, 7, 1.6), 0, -5, 0, 0.3, 0, side * 0.8);
        }
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            PartDefinition arm = part(body, "arm" + i, cubes().add(SCALE, -3.5, -3, -3.5, 7, 15, 7)
                    .add(HORN, -4.4, -4.2, -4.4, 8.8, 5, 8.8), side * 13.5, -5, -3);
            PartDefinition fore = part(arm, "fore", cubes().add(SCALE, -3, -1, -3, 6, 12, 6).add(HORN, side * 2.4 - 1, -2, 1, 2, 7, 4), 0, 12, 0, -0.35, 0, 0);
            for (int c = 0; c < 4; c++) {
                part(fore, "claw" + c, cubes().add(HORN, -0.9, 0, -0.9, 1.8, 6, 1.8), -2.4 + c * 1.6, 10, -1.5, -0.75, 0, (c - 1.5) * -0.2);
            }
            PartDefinition leg = part(root, "leg" + i, cubes().add(SCALE, -4.5, -2, -4.5, 9, 10, 9), side * 7, 13, 5);
            Skin.Cubes foot = cubes().add(SCALE, -4, 0, -5, 8, 3.5, 9);
            for (int c = -1; c <= 1; c++) {
                foot.add(HORN, c * 2.6 - 0.9, 1.6, -8, 1.8, 1.9, 4);
            }
            part(leg, "foot", foot, 0, 7.5, 0);
        }
        for (int i = 0; i < TAILS; i++) {
            PartDefinition tail = body;
            for (int s = 0; s < SEGMENTS; s++) {
                double w = 5.4 - s * 0.55;
                Skin.Cubes cubes = cubes().add(SCALE, -w / 2, -w / 2, -0.8, w, w, 11);
                if (s > 1) {
                    cubes.add(HORN, -0.6, -w / 2 - 1.6, 3, 1.2, 2.2, 3);
                }
                tail = part(tail, "tail" + i + "_" + s, cubes, s == 0 ? (i - 4.5) * 1.7 : 0, s == 0 ? -2 + (i % 2) * 5 : 0, s == 0 ? 6.5 : 10);
            }
            part(tail, "tip", cubes().add(HORN, -0.8, -0.8, 0, 1.6, 1.6, 7), 0, 0, 9.5);
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(TenrootRenderState state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float breath = Mth.sin(age * 0.05F);
        float bound = state.phase == Phase.BEAST ? 0 : Mth.clamp(state.phase == Phase.SEALED ? state.phaseTime / 12 : 1, 0, 1);
        float windup = state.attack == Attack.NONE ? 0 : Mth.clamp(state.attackTime
                / (state.attack == Attack.SWEEP ? TenrootEntity.SWEEP_WINDUP : TenrootEntity.BOMB_WINDUP), 0, 1);
        boolean sweep = state.attack == Attack.SWEEP;
        float since = state.attackTime - TenrootEntity.SWEEP_WINDUP;
        float slam = sweep && since > 0 ? Mth.clamp(since / 2, 0, 1) * Mth.clamp((TenrootEntity.SWEEP_WINDUP + 14 - state.attackTime) / 7, 0, 1) : 0;
        float raise = sweep ? since > 0 ? 0 : Mth.sin(windup * Mth.HALF_PI) : 0;
        float bomb = state.attack == Attack.BOMB ? Mth.clamp(state.attackTime / 10, 0, 1)
                * Mth.clamp((TenrootEntity.BOMB_WINDUP + 14 - state.attackTime) / 8, 0, 1) : 0;

        body.y += breath * 0.6F;
        body.xRot = 0.12F + raise * -0.22F + slam * 0.2F;
        head.yRot = Mth.clamp(state.yRot, -40, 40) * Mth.DEG_TO_RAD * (1 - bound);
        head.xRot = Mth.clamp(state.xRot, -30, 35) * Mth.DEG_TO_RAD - body.xRot - bound * 0.45F - bomb * 0.12F;
        jaw.xRot = 0.1F + breath * 0.04F + bomb * 0.75F + raise * 0.5F + bound * 0.6F;
        if (bound > 0) { // pumipiglas
            head.zRot = Mth.sin(age * 1.3F) * 0.06F * bound;
            body.zRot = Mth.sin(age * 0.9F) * 0.03F * bound;
        }
        // Kumukurap paminsan-minsan; dilat na dilat kapag umaatake o nakagapos.
        float blink = Math.max(0, 1 - Math.abs(age % 90 - 4) / 3) * (1 - Math.max(bound, windup));
        float narrow = 0.16F * (1 - Math.max(bound, windup));
        upperLid.yScale = Math.max(0.02F, narrow + blink * 0.84F);
        lowerLid.yScale = Math.max(0.02F, narrow * 0.6F + blink * 0.3F);

        float walk = Math.min(state.walkAnimationSpeed * 1.6F, 1);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            float swing = Mth.cos(state.walkAnimationPos * 0.3F + i * Mth.PI) * walk;
            legs[i].xRot = -swing * 0.5F;
            arms[i].xRot = swing * 0.5F - 0.1F - raise * 0.9F + slam * 0.5F - body.xRot;
            arms[i].zRot = -side * (0.16F + breath * 0.02F + raise * 0.5F + bound * 0.5F);
        }

        for (int i = 0; i < TAILS; i++) {
            float fan = (i - 4.5F) / 4.5F;
            float ring = Mth.wrapDegrees(i * 36 + 18) * Mth.DEG_TO_RAD;
            for (int s = 0; s < SEGMENTS; s++) {
                ModelPart part = tails[i][s];
                float wave = age * 0.07F + i * 1.3F - s * 0.55F;
                float yaw = (s == 0 ? fan * 1.0F : fan * 0.05F) + Mth.sin(wave) * 0.12F;
                float pitch = (s == 0 ? 0.55F + (i % 2) * 0.35F : s < 4 ? 0.1F : -0.12F) + Mth.cos(wave * 0.8F) * 0.1F;
                // Hampas: tataas lahat, saka babagsak sa sampung direksiyon.
                yaw = Mth.lerp(raise, yaw, s == 0 ? fan * 0.7F : 0);
                pitch = Mth.lerp(raise, pitch, s == 0 ? 1.25F : 0.12F);
                yaw = Mth.lerp(slam, yaw, s == 0 ? ring : 0);
                pitch = Mth.lerp(slam, pitch, s == 0 ? 0.35F : s == 1 ? -0.55F : s == 2 ? -0.2F : 0.02F);
                // Bomba: nakakurba paharap ang mga buntot sa ibabaw ng ulo, nakaturo sa bola.
                pitch = Mth.lerp(bomb, pitch, s == 0 ? 1.0F : 0.32F);
                yaw = Mth.lerp(bomb, yaw, s == 0 ? fan * 0.9F : -fan * 0.12F);
                pitch = Mth.lerp(bound, pitch, (s == 0 ? 0.3F : 0) + Mth.sin(age * 0.8F + i + s) * 0.07F);
                part.yRot = yaw;
                part.xRot = pitch;
            }
        }
    }
}
