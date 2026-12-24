package com.leonard.animecraft.client.dragon;

import net.minecraft.client.model.geom.builders.CubeListBuilder;

/** Mga rehiyon ng 256x256 na texture; iisa ang ayos sa lahat ng dragon, iba lang ang kulay. */
public enum Skin {
    SCALE(0, 0), MEMBRANE(0, 100), BELLY(0, 160), HORN(128, 160), GLOW(192, 160), MANE(0, 200), MOUTH(192, 200);

    private final int u;
    private final int v;

    Skin(int u, int v) {
        this.u = u;
        this.v = v;
    }

    /** Listahan ng kahon na sunod-sunod na dinadagdagan: {@code cubes().add(SCALE, ...)}. */
    public static final class Cubes {
        final CubeListBuilder builder = CubeListBuilder.create();

        public Cubes add(Skin skin, double x, double y, double z, double w, double h, double d) {
            builder.texOffs(skin.u, skin.v).addBox((float) x, (float) y, (float) z, (float) w, (float) h, (float) d);
            return this;
        }

        public CubeListBuilder builder() {
            return builder;
        }
    }

    public static Cubes cubes() {
        return new Cubes();
    }
}
