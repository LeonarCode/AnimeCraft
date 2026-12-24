package com.leonard.animecraft.client.dragon;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

import static com.leonard.animecraft.client.dragon.Skin.BELLY;
import static com.leonard.animecraft.client.dragon.Skin.GLOW;
import static com.leonard.animecraft.client.dragon.Skin.HORN;
import static com.leonard.animecraft.client.dragon.Skin.MOUTH;
import static com.leonard.animecraft.client.dragon.Skin.SCALE;
import static com.leonard.animecraft.client.dragon.Skin.cubes;

/** Mga bahaging pareho sa lahat ng dragon: ulo, panga, at mga kadena ng leeg o buntot. */
public abstract class DragonModel extends EntityModel<DragonRenderState> {
    protected DragonModel(ModelPart root) {
        super(root);
    }

    /** Hinahanap ang name0, name1, ... na magkakapatong. */
    public static ModelPart[] chain(ModelPart parent, String name) {
        List<ModelPart> parts = new ArrayList<>();
        while (parent.hasChild(name + parts.size())) {
            parent = parent.getChild(name + parts.size());
            parts.add(parent);
        }
        return parts.toArray(ModelPart[]::new);
    }

    static LayerDefinition layer(MeshDefinition mesh) {
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static PartDefinition part(PartDefinition parent, String name, Skin.Cubes cubes, double x, double y, double z) {
        return part(parent, name, cubes, x, y, z, 0, 0, 0);
    }

    public static PartDefinition part(PartDefinition parent, String name, Skin.Cubes cubes, double x, double y, double z,
                               double xRot, double yRot, double zRot) {
        return parent.addOrReplaceChild(name, cubes.builder, PartPose.offsetAndRotation((float) x, (float) y, (float) z,
                (float) xRot, (float) yRot, (float) zRot));
    }

    /** Ulo na may nguso, kilay, umiilaw na mata, ngipin at panga; ang sungay ay nasa bawat dragon. */
    static PartDefinition head(PartDefinition parent, double width, double snout, double y, double z) {
        double w = width / 2;
        double s = w * 0.68;
        Skin.Cubes skull = cubes().add(SCALE, -w, -4, -7, width, 6, 8)
                .add(SCALE, -s, -2, -7 - snout, s * 2, 3.6, snout)
                .add(SCALE, -s * 0.8, -2.8, -7 - snout, s * 1.6, 1.4, 2.5); // butas ng ilong
        for (int side = -1; side <= 1; side += 2) {
            skull.add(HORN, side * w - 0.9, -4.9, -7.6, 1.8, 1.6, 6) // kilay
                    .add(GLOW, side * w - 0.35, -3.2, -6.4, 0.7, 1.5, 2.6);
            for (int i = 0; i < 3; i++) {
                skull.add(HORN, side * (s - 0.5) - 0.4, 1.4, -6.6 - snout + i * snout * 0.32, 0.8, 1.9 - i * 0.4, 0.9);
            }
        }
        PartDefinition head = part(parent, "head", skull, 0, y, z);
        Skin.Cubes jaw = cubes().add(SCALE, -s * 0.92, 0.2, -6.4 - snout, s * 1.84, 1.8, snout + 6)
                .add(MOUTH, -s * 0.7, 0, -6 - snout, s * 1.4, 0.5, snout + 5);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                jaw.add(HORN, side * (s * 0.92 - 0.5) - 0.35, -1.1, -5.8 - snout + i * snout * 0.32, 0.7, 1.5, 0.7);
            }
        }
        part(head, "jaw", jaw, 0, 1.6, 0);
        return head;
    }

    /** Paliit na kadena patungo sa likod (+z), may tiyan at tinik. */
    static PartDefinition tail(PartDefinition parent, int count, double length, double from, double to, double y, double z, Skin spike) {
        for (int i = 0; i < count; i++) {
            double w = Mth.lerp((double) i / (count - 1), from, to);
            Skin.Cubes cubes = cubes().add(SCALE, -w / 2, -w / 2, -0.5, w, w, length + 1)
                    .add(BELLY, -w * 0.38, w / 2 - 0.4, 0, w * 0.76, 0.9, length);
            if (spike != null) {
                cubes.add(spike, -0.6, -w / 2 - w * 0.4, length * 0.3, 1.2, w * 0.45, length * 0.45);
            }
            parent = part(parent, "tail" + i, cubes, 0, i == 0 ? y : 0, i == 0 ? z : length);
        }
        return parent;
    }
}
