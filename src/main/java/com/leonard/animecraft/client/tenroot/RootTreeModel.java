package com.leonard.animecraft.client.tenroot;

import com.leonard.animecraft.client.dragon.Skin;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.RandomSource;

import static com.leonard.animecraft.client.dragon.DragonModel.part;
import static com.leonard.animecraft.client.dragon.Skin.BELLY;
import static com.leonard.animecraft.client.dragon.Skin.GLOW;
import static com.leonard.animecraft.client.dragon.Skin.HORN;
import static com.leonard.animecraft.client.dragon.Skin.MANE;
import static com.leonard.animecraft.client.dragon.Skin.SCALE;
import static com.leonard.animecraft.client.dragon.Skin.cubes;

/** Higanteng puno: pilipit na katawan, sampung ugat (dating mga buntot), kalbong sanga at bulaklak na may mata sa tuktok. */
public class RootTreeModel extends EntityModel<TenrootRenderState> {
    private static final int TRUNK = 7;

    public RootTreeModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        RandomSource random = RandomSource.create(10);
        for (int i = 0; i < 10; i++) {
            double length = 13 + random.nextDouble() * 5;
            PartDefinition a = part(root, "root" + i, cubes().add(SCALE, -3.2, -3, -length, 6.4, 6, length), 0, 13, 0, 0.62, i * Math.PI / 5 + random.nextDouble() * 0.2, 0);
            PartDefinition b = part(a, "b", cubes().add(SCALE, -2.4, -2.2, -13, 4.8, 4.6, 14), 0, 0, -length + 0.5, -0.5, (random.nextDouble() - 0.5) * 0.7, 0);
            part(b, "c", cubes().add(HORN, -1.4, -1.4, -12, 2.8, 2.8, 13), 0, 0.4, -12.5, 0.1, (random.nextDouble() - 0.5) * 0.9, 0);
        }
        PartDefinition trunk = root;
        for (int i = 0; i < TRUNK; i++) {
            double w = 17 - i * 1.5;
            Skin.Cubes cubes = cubes().add(SCALE, -w / 2, -10, -w / 2, w, 11, w);
            trunk = part(trunk, "trunk" + i, cubes, 0, i == 0 ? 24 : -9.6, 0, (i % 2 == 0 ? 1 : -1) * 0.05, 0.34, (i % 3 - 1) * 0.05);
            for (int r = 0; r < 4; r++) { // mga ugat na nakapulupot sa katawan
                double angle = r * Math.PI / 2 + 0.4;
                part(trunk, "coil" + r, cubes().add(r % 2 == 0 ? HORN : SCALE, -1.8, -11.5, -1.8, 3.6, 12.5, 3.6),
                        Math.cos(angle) * w * 0.52, 0, Math.sin(angle) * w * 0.52, Math.cos(angle) * -0.32, 0, Math.sin(angle) * -0.32 - 0.1);
            }
            if (i >= 3) {
                for (int b = 0; b < 3; b++) {
                    double yaw = b * Math.PI * 2 / 3 + i * 1.1;
                    branch(trunk, "branch" + b, random, 0, -6 - b, 0, 0.75 + random.nextDouble() * 0.3, yaw, 17 - (i - 3) * 1.5, 4.2 - (i - 3) * 0.4, 3);
                }
            }
        }
        // Bulaklak sa tuktok: mga talulot na nakasara sa umiilaw na mata.
        PartDefinition flower = part(trunk, "flower", cubes().add(BELLY, -3.5, -9, -3.5, 7, 9, 7).add(GLOW, -2.5, -13, -2.5, 5, 5, 5), 0, -9.5, 0);
        for (int i = 0; i < 6; i++) {
            PartDefinition petal = part(flower, "petal" + i, cubes().add(MANE, -2.6, -9, -0.6, 5.2, 9, 1.2), 0, -1, 0, 0, i * Math.PI / 3, 0);
            petal.addOrReplaceChild("out", cubes().add(HORN, -2.2, -9, -5.5, 4.4, 10, 1).builder(),
                    net.minecraft.client.model.geom.PartPose.rotation(0.28F, 0, 0));
        }
        // Sangang pinagkakabitan ng bunga, laging nasa harap.
        PartDefinition bough = part(root, "bough", cubes().add(SCALE, -2.4, -2.4, -13, 4.8, 4.8, 14), 0, -23, 0, -0.12, 0, 0);
        PartDefinition end = part(bough, "end", cubes().add(SCALE, -1.6, -1.6, -9.5, 3.2, 3.2, 10), 0, 0, -12.6, 0.22, 0, 0);
        part(end, "twig", cubes().add(HORN, -0.7, -0.7, -8, 1.4, 1.4, 8), 0, 0, -6, -0.7, 0.6, 0);
        part(end, "twig2", cubes().add(HORN, -0.7, -0.7, -8, 1.4, 1.4, 8), 0, 0, -4, -0.6, -0.8, 0);
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void branch(PartDefinition parent, String name, RandomSource random, double x, double y, double z,
                               double tilt, double yaw, double length, double width, int depth) {
        double w = width / 2;
        Skin.Cubes cubes = cubes().add(depth == 3 ? SCALE : HORN, -w, -length, -w, width, length + 1, width);
        if (depth == 1) {
            cubes.add(GLOW, -0.6, -length - 1.2, -0.6, 1.2, 1.4, 1.2); // pulang usbong
        }
        PartDefinition branch = part(parent, name, cubes, x, y, z, tilt, yaw, 0);
        if (depth > 1) {
            branch(branch, "a", random, 0, -length + 0.5, 0, 0.3 + random.nextDouble() * 0.4, random.nextDouble() * 6, length * 0.72, width * 0.66, depth - 1);
            branch(branch, "b", random, 0, -length * 0.65, 0, 0.7 + random.nextDouble() * 0.4, random.nextDouble() * 6, length * 0.6, width * 0.5, depth - 1);
        }
    }
}
