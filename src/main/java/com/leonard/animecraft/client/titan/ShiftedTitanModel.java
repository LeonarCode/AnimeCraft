package com.leonard.animecraft.client.titan;

import com.leonard.animecraft.titan.TitanForm;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;

/**
 * Ang titan ng player: payat at maskulado, mahaba ang buhok, matulis ang tainga, walang labi kaya litaw ang ngipin.
 * Sadyang iba sa Stonehide na malapad at gawa sa bato. 66 pixels ang taas; nasa y = 24 ang lupa.
 */
public class ShiftedTitanModel extends EntityModel<AvatarRenderState> {
    static final float HEIGHT = 66 / 16F;

    /** Mga rehiyon ng 256x256 na texture. */
    private enum Skin {
        FLESH(0, 0), MUSCLE(0, 100), HAIR(0, 160), TEETH(128, 160), EYE(192, 160), CRYSTAL(128, 200), DARK(0, 220);

        private final int u;
        private final int v;

        Skin(int u, int v) {
            this.u = u;
            this.v = v;
        }
    }

    private static final class Cubes {
        private final CubeListBuilder builder = CubeListBuilder.create();

        private Cubes add(Skin skin, double x, double y, double z, double w, double h, double d) {
            builder.texOffs(skin.u, skin.v).addBox((float) x, (float) y, (float) z, (float) w, (float) h, (float) d);
            return this;
        }
    }

    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart hair;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightForearm;
    private final ModelPart leftForearm;
    private final ModelPart crystal;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart rightShin;
    private final ModelPart leftShin;

    public ShiftedTitanModel(ModelPart root) {
        super(root);
        torso = root.getChild("torso");
        head = torso.getChild("head");
        jaw = head.getChild("jaw");
        hair = head.getChild("hair");
        rightArm = torso.getChild("right_arm");
        leftArm = torso.getChild("left_arm");
        rightForearm = rightArm.getChild("forearm");
        leftForearm = leftArm.getChild("forearm");
        crystal = rightForearm.getChild("crystal");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        rightShin = rightLeg.getChild("shin");
        leftShin = leftLeg.getChild("shin");
    }

    ModelPart arm(boolean right) {
        return right ? rightArm : leftArm;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "pelvis", new Cubes().add(Skin.FLESH, -6.5, -3, -4, 13, 7, 8)
                .add(Skin.HAIR, -7.2, -2.6, -4.8, 14.4, 5, 9.6) // punit na tela sa baywang
                .add(Skin.HAIR, -3, 2.4, -4.7, 2.6, 8, 0.8).add(Skin.HAIR, -0.4, 2.4, -4.7, 2.8, 6, 0.8)
                .add(Skin.HAIR, -5.4, 2.4, -4.6, 2.2, 4.5, 0.8).add(Skin.HAIR, 2.6, 2.4, -4.6, 2.6, 5, 0.8)
                .add(Skin.HAIR, -4.5, 2.4, 3.9, 4, 7, 0.8).add(Skin.HAIR, -0.3, 2.4, 3.9, 4.6, 5.5, 0.8), 0, -6, 0);

        Cubes trunk = new Cubes()
                .add(Skin.FLESH, -6, -9, -3.5, 12, 9, 7)
                .add(Skin.FLESH, -8, -14, -4.5, 16, 6, 9)
                .add(Skin.FLESH, -10, -21, -5.2, 20, 9, 10.5)
                .add(Skin.MUSCLE, -6, -23.5, -3, 12, 3, 7) // trapezius
                .add(Skin.MUSCLE, -0.6, -20, -5.9, 1.2, 8, 1) // gitna ng dibdib
                .add(Skin.FLESH, -9, -20, -6.6, 8.2, 7, 2)
                .add(Skin.FLESH, 0.8, -20, -6.6, 8.2, 7, 2)
                .add(Skin.FLESH, -8.5, -19.5, 4.6, 7.5, 8, 1.5) // likod
                .add(Skin.FLESH, 1, -19.5, 4.6, 7.5, 8, 1.5)
                .add(Skin.MUSCLE, -0.7, -21, 4.8, 1.4, 20, 1); // gulugod
        for (int row = 0; row < 3; row++) {
            for (int side = -1; side <= 1; side += 2) {
                trunk.add(Skin.FLESH, side < 0 ? -4.4 : 0.4, -11.4 + row * 3.6, -4.6 + row * 0.2, 4, 3, 1.4); // abs
                trunk.add(Skin.MUSCLE, side < 0 ? -8.4 : 5.4, -13 + row * 1.9, -4.9, 3, 1, 1); // tadyang
            }
        }
        PartDefinition torso = part(root, "torso", trunk, 0, -8, 0);
        part(torso, "neck", new Cubes().add(Skin.MUSCLE, -3, -4, -2.5, 6, 5, 5.5), 0, -22.5, -0.5);

        Cubes skull = new Cubes()
                .add(Skin.FLESH, -4.5, -11, -5, 9, 8, 9)
                .add(Skin.FLESH, -4.5, -3.2, -0.5, 9, 3.2, 4.5)
                .add(Skin.DARK, -4, -3.4, -4.4, 8, 3, 4.4) // loob ng bibig
                .add(Skin.FLESH, -4.6, -8.7, -5.7, 9.2, 1.4, 1) // kilay
                .add(Skin.DARK, -3.9, -7.4, -5.2, 3, 1.9, 0.4)
                .add(Skin.DARK, 0.9, -7.4, -5.2, 3, 1.9, 0.4)
                .add(Skin.EYE, -3.1, -7, -5.45, 1.5, 1.1, 0.4)
                .add(Skin.EYE, 1.6, -7, -5.45, 1.5, 1.1, 0.4)
                .add(Skin.FLESH, -0.9, -7.6, -6.3, 1.8, 3, 1.6) // ilong
                .add(Skin.FLESH, -4.4, -5.2, -5.4, 2.4, 1.2, 1) // pisngi
                .add(Skin.FLESH, 2, -5.2, -5.4, 2.4, 1.2, 1);
        PartDefinition head = part(torso, "head", skull, 0, -25, -1.5);
        Cubes upper = new Cubes();
        Cubes lower = new Cubes().add(Skin.FLESH, -4.1, 0.6, -5, 8.2, 2.6, 6.5).add(Skin.MUSCLE, -4.3, -2.6, -1.6, 0.8, 4, 2.4).add(Skin.MUSCLE, 3.5, -2.6, -1.6, 0.8, 4, 2.4);
        for (int i = 0; i < 6; i++) {
            upper.add(Skin.TEETH, -3.85 + i * 1.3, -3.6, -5.3, 1.15, 1.9, 0.9);
            lower.add(Skin.TEETH, -3.85 + i * 1.3, -0.9, -5.2, 1.15, 1.7, 0.9);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 2; i++) { // mga ngipin sa gilid
                upper.add(Skin.TEETH, side < 0 ? -4.3 : 3.5, -3.6, -4.2 + i * 1.3, 0.8, 1.9, 1.1);
                lower.add(Skin.TEETH, side < 0 ? -4.2 : 3.4, -0.9, -4.1 + i * 1.3, 0.8, 1.7, 1.1);
            }
            head.addOrReplaceChild(side < 0 ? "right_ear" : "left_ear", new Cubes().add(Skin.FLESH, -0.5, -3.6, 0, 1, 4, 2).builder,
                    PartPose.offsetAndRotation(side * 5, -5.5F, -1.5F, -0.5F, 0, side * 0.35F));
        }
        part(head, "teeth", upper, 0, 0, 0);
        part(head, "jaw", lower, 0, -0.8, 0);

        PartDefinition hair = part(head, "hair", new Cubes().add(Skin.HAIR, -5, -12, -5.2, 10, 3, 10)
                .add(Skin.HAIR, -5, -10, 1.6, 10, 8, 3), 0, 0, 0);
        double[] bangs = {3.6, 2.2, 4.2, 1.8, 3.2, 4.4};
        for (int i = 0; i < 6; i++) {
            strand(hair, "bang" + i, -5 + i * 1.7, -11.6, -5.6, 1.6, bangs[i], 1, -0.12, 0, (i - 2.5) * -0.07);
        }
        for (int i = 0; i < 6; i++) { // magulong buhok hanggang balikat
            strand(hair, "back" + i, -5 + i * 1.7, -5, 3 + (i % 2) * 0.6, 1.7, 9 + (i * 5 % 4), 1.8, 0.22 + (i % 3) * 0.07, 0, (i - 2.5) * -0.09);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                strand(hair, (side < 0 ? "right" : "left") + i, side * 5.1 - 0.6, -11, -3.6 + i * 2.2, 1.3, 9 + (i * 2 + side) % 4, 2,
                        i * 0.06, 0, side * -(0.1 + i * 0.05));
            }
        }

        for (int side = -1; side <= 1; side += 2) {
            Cubes upperArm = new Cubes()
                    .add(Skin.FLESH, side < 0 ? -4.6 : -3, -3, -4, 7.6, 7.5, 8)
                    .add(Skin.FLESH, -2.8, 3, -3, 5.6, 11, 6)
                    .add(Skin.FLESH, -2.4, 5, -3.7, 4.8, 6, 1.4) // biceps
                    .add(Skin.MUSCLE, side < 0 ? -3.1 : 2.3, 4, -1.5, 0.8, 8.5, 3);
            PartDefinition arm = part(torso, side < 0 ? "right_arm" : "left_arm", upperArm, side * 12.5, -18, 0);
            Cubes lowerArm = new Cubes()
                    .add(Skin.FLESH, -2.7, -0.5, -3, 5.4, 7, 6)
                    .add(Skin.FLESH, -2.1, 6, -2.4, 4.2, 6, 4.8)
                    .add(Skin.MUSCLE, side < 0 ? -2.95 : 2.15, 0.5, -1.4, 0.8, 9, 2.8)
                    .add(Skin.FLESH, -2.6, 11.5, -3, 5.2, 5.5, 5.8)
                    .add(Skin.FLESH, side < 0 ? 1.8 : -3.4, 12, -3.4, 1.6, 4, 2.2); // hinlalaki
            for (int i = 0; i < 4; i++) {
                lowerArm.add(Skin.MUSCLE, -2.5 + i * 1.3, 16.3, -3.2, 1.1, 1.2, 1.4); // buko ng kamao
            }
            PartDefinition forearm = part(arm, "forearm", lowerArm, 0, 13.5, 0);
            if (side < 0) {
                PartDefinition crystal = part(forearm, "crystal", new Cubes().add(Skin.CRYSTAL, -3.3, 9, -3.7, 6.6, 8.7, 7.2), 0, 0, 0);
                double[][] spikes = {{-2, 17, -2, 0.2, 0.25}, {2, 17, -1, 0.15, -0.3}, {0, 17, 1.5, -0.25, 0}, {-3, 12, 1, -0.3, 1.0}, {3, 12, -1, 0.3, -1.0}, {0, 11, 3, -1.0, 0}};
                for (int i = 0; i < spikes.length; i++) {
                    double[] s = spikes[i];
                    crystal.addOrReplaceChild("spike" + i, new Cubes().add(Skin.CRYSTAL, -1.1, -1, -1.1, 2.2, 5.5, 2.2).add(Skin.CRYSTAL, -0.6, 4, -0.6, 1.2, 3, 1.2).builder,
                            PartPose.offsetAndRotation((float) s[0], (float) s[1], (float) s[2], (float) s[3], 0, (float) s[4]));
                }
            }

            PartDefinition leg = part(root, side < 0 ? "right_leg" : "left_leg", new Cubes()
                    .add(Skin.FLESH, -3.6, -1, -4, 7.2, 9, 8)
                    .add(Skin.FLESH, -3.1, 8, -3.5, 6.2, 6, 7)
                    .add(Skin.MUSCLE, side < 0 ? -3.9 : 3.1, 1, -2, 0.8, 11, 4)
                    .add(Skin.FLESH, -2.4, 1, -4.6, 4.8, 9, 1.2), side * 3.9, -5, 0);
            part(leg, "shin", new Cubes()
                    .add(Skin.FLESH, -2.4, -1.6, -4, 4.8, 3.6, 1.6) // tuhod
                    .add(Skin.FLESH, -2.9, 0, -3, 5.8, 8, 7)
                    .add(Skin.FLESH, -2.2, 8, -2.4, 4.4, 7, 5)
                    .add(Skin.MUSCLE, -0.6, 2, -3.4, 1.2, 11, 0.8)
                    .add(Skin.FLESH, -2.9, 14, -7, 5.8, 2, 10)
                    .add(Skin.FLESH, -2.9, 14.4, -8.4, 1.9, 1.6, 1.8)
                    .add(Skin.FLESH, -0.8, 14.4, -8.6, 1.7, 1.6, 2)
                    .add(Skin.FLESH, 1.1, 14.4, -8.4, 1.8, 1.6, 1.8), 0, 13, 0);
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static PartDefinition part(PartDefinition parent, String name, Cubes cubes, double x, double y, double z) {
        return parent.addOrReplaceChild(name, cubes.builder, PartPose.offset((float) x, (float) y, (float) z));
    }

    private static void strand(PartDefinition hair, String name, double x, double y, double z, double w, double h, double d,
                               double xRot, double yRot, double zRot) {
        hair.addOrReplaceChild(name, new Cubes().add(Skin.HAIR, 0, 0, 0, w, h, d).add(Skin.HAIR, w * 0.2, h - 0.4, d * 0.2, w * 0.6, 1.8, d * 0.6).builder,
                PartPose.offsetAndRotation((float) x, (float) y, (float) z, (float) xRot, (float) yRot, (float) zRot));
    }

    @Override
    public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        ShiftedTitan titan = state.getDataOrDefault(ShiftedTitan.KEY, ShiftedTitan.IDLE);
        float speed = Math.min(state.walkAnimationSpeed, 1);
        float step = Mth.cos(state.walkAnimationPos * 0.33F) * speed;
        float lift = Mth.sin(state.walkAnimationPos * 0.33F) * speed;
        float breath = Mth.sin(state.ageInTicks * 0.07F);
        float pitch = state.xRot * Mth.DEG_TO_RAD;

        head.yRot = Mth.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD;
        head.xRot = pitch * 0.7F - 0.1F;
        jaw.xRot = 0.1F + breath * 0.03F;
        torso.xRot = 0.13F + speed * 0.12F + breath * 0.012F;
        torso.yRot = -step * 0.14F;
        hair.xRot = speed * 0.04F;

        rightLeg.xRot = step * 0.75F;
        leftLeg.xRot = -step * 0.75F;
        rightShin.xRot = 0.08F + Math.max(0, lift) * 0.8F;
        leftShin.xRot = 0.08F + Math.max(0, -lift) * 0.8F;
        rightLeg.zRot = 0.05F;
        leftLeg.zRot = -0.05F;
        // Nakahandang suntukan: bahagyang nakataas ang dalawang kamao.
        rightArm.xRot = -0.25F - step * 0.7F;
        leftArm.xRot = -0.25F + step * 0.7F;
        rightArm.zRot = 0.2F + breath * 0.02F;
        leftArm.zRot = -0.2F - breath * 0.02F;
        rightForearm.xRot = -0.75F;
        leftForearm.xRot = -0.75F;
        crystal.visible = titan.action() == TitanForm.Action.SMASH;

        float time = titan.time();
        switch (titan.action()) {
            case RISE -> rise(time);
            case PUNCH_RIGHT -> punch(rightArm, rightForearm, 1, time, pitch);
            case PUNCH_LEFT -> punch(leftArm, leftForearm, -1, time, pitch);
            case SMASH -> smash(time, pitch);
            default -> {
            }
        }
    }

    /** Nakayuko muna, saka titindig at uungol sa langit na nakabuka ang mga braso. */
    private void rise(float time) {
        float roar = ease((time - 6) / 6) * (1 - ease((time - TitanForm.RISE_TICKS + 7) / 7));
        float crouch = 1 - ease(time / 9);
        float shake = Mth.sin(time * 2.6F) * 0.03F * roar;
        torso.xRot += crouch * 0.8F - roar * 0.35F;
        head.xRot = Mth.lerp(roar, head.xRot, -0.55F) + shake;
        jaw.xRot = Mth.lerp(roar, jaw.xRot, 0.75F);
        rightArm.zRot += roar * 0.75F;
        leftArm.zRot -= roar * 0.75F;
        rightArm.xRot = Mth.lerp(roar, rightArm.xRot, 0.35F) + shake;
        leftArm.xRot = Mth.lerp(roar, leftArm.xRot, 0.35F) - shake;
        rightForearm.xRot = Mth.lerp(roar, rightForearm.xRot, -1.1F);
        leftForearm.xRot = Mth.lerp(roar, leftForearm.xRot, -1.1F);
    }

    /** Hihila ang balikat pabalik, saka ibubuhos ang buong katawan sa suntok. */
    private void punch(ModelPart arm, ModelPart forearm, int side, float time, float pitch) {
        float back = ease(time / 3) * (1 - ease((time - 3) / 2));
        float out = ease((time - 3) / 2) * (1 - ease((time - 7) / 6));
        torso.yRot += side * (back * 0.45F - out * 0.6F);
        torso.xRot += out * (0.2F + Math.max(0, pitch) * 0.5F);
        head.yRot -= side * (back * 0.45F - out * 0.6F);
        arm.xRot = Mth.lerp(out, arm.xRot + back * 0.9F, -1.5F + Mth.clamp(pitch, -0.8F, 1) * 0.6F);
        arm.zRot = Mth.lerp(out, arm.zRot, side * -0.25F);
        forearm.xRot = Mth.lerp(out, forearm.xRot - back * 0.9F, -0.05F);
        jaw.xRot += out * 0.35F;
    }

    /** Itataas ang tumigas na kamao sa ibabaw ng ulo saka ibabagsak. */
    private void smash(float time, float pitch) {
        float up = ease(time / 10);
        float down = ease((time - 12) / 3);
        float fade = 1 - ease((time - 20) / 8);
        float raise = up * (1 - down);
        float hit = down * fade;
        torso.xRot += -raise * 0.35F + hit * (0.45F + Math.max(0, pitch) * 0.35F);
        torso.yRot += raise * 0.35F - hit * 0.45F;
        head.yRot -= raise * 0.35F - hit * 0.45F;
        rightArm.xRot = Mth.lerp(hit, Mth.lerp(raise, rightArm.xRot, -2.9F), -1.1F);
        rightForearm.xRot = Mth.lerp(hit, Mth.lerp(raise, rightForearm.xRot, -0.5F), -0.1F);
        rightLeg.xRot += hit * 0.35F;
        leftLeg.xRot -= hit * 0.5F;
        leftShin.xRot += hit * 0.5F;
        jaw.xRot += (raise + hit) * 0.5F;
    }

    static float ease(float t) {
        float c = Mth.clamp(t, 0, 1);
        return c * c * (3 - 2 * c);
    }
}
