package com.leonard.animecraft.client.sword;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.util.Mth;

/** Pose ng player habang nasa signature move. Radians ang mga braso, degrees ang hilig at ikot ng katawan. */
public record SwordPose(float amount, float rightX, float rightZ, float leftX, float leftZ, float lean, float spin) {
    public static final SwordPose NONE = new SwordPose(0, 0, 0, 0, 0, 0, 0);
    public static final RenderStateDataKey<SwordPose> KEY = RenderStateDataKey.create(() -> "animecraft sword pose");

    /** Dalawang kamay na nakataas ang espada. */
    static SwordPose raise(float time) {
        return new SwordPose(ease(time / 5), -2.85F, -0.25F, -2.85F, 0.25F, -8 * ease(time / 5), 0);
    }

    /** Pagbagsak ng espada mula sa taas, saka unti-unting babalik sa normal. */
    static SwordPose swingDown(float time) {
        float down = ease(time / 3);
        float fade = 1 - ease((time - 7) / 5);
        float arm = Mth.lerp(down, -2.85F, -0.55F);
        return new SwordPose(fade, arm, -0.25F, arm, 0.25F, Mth.lerp(down, -8, 18) * fade, 0);
    }

    /** Isang kamay na nakaatras sa itaas, parang maghahagis ng sibat; nakaturo ang kaliwa sa target. */
    static SwordPose javelin(float time) {
        float t = ease(time / 4);
        return new SwordPose(t, -2.75F, 0.2F, -1.4F, 0.15F, -14 * t, 0);
    }

    static SwordPose thrown(float time) {
        float fade = 1 - ease((time - 5) / 5);
        return new SwordPose(fade, Mth.lerp(ease(time / 2.5F), -2.75F, -0.5F), -0.2F, 0.5F, -0.3F, 22 * ease(time / 2.5F) * fade, 0);
    }

    /** Nakaatras ang espada, handang sumaksak. */
    static SwordPose drawBack(float time) {
        float t = ease(time / 4);
        return new SwordPose(t, 0.75F, 0.25F, -1.3F, 0.3F, 14 * t, 0);
    }

    static SwordPose thrust(float time) {
        float fade = 1 - ease((time - 8) / 5);
        return new SwordPose(fade, -1.55F, 0, 0.9F, -0.35F, 30 * fade, 0);
    }

    /** Nakabuka ang espada habang umiikot ang buong katawan. */
    static SwordPose whirl(float time, float duration) {
        float fade = Math.min(ease(time / 3), 1 - ease((time - duration) / 4));
        return new SwordPose(fade, -1.35F, 0.75F, 0.5F, -0.9F, 12 * fade, time < duration ? -time * 42 : 0);
    }

    static float ease(float t) {
        float c = Mth.clamp(t, 0, 1);
        return c * c * (3 - 2 * c);
    }
}
