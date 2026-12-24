package com.leonard.animecraft.client.tenroot;

import com.leonard.animecraft.entity.TenrootEntity.Attack;
import com.leonard.animecraft.entity.TenrootEntity.Phase;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;

public class TenrootRenderState extends LivingEntityRenderState {
    Phase phase = Phase.BEAST;
    float phaseTime;
    Attack attack = Attack.NONE;
    float attackTime;
    /** Kaugnay ng posisyon ng Tenroot. */
    Vec3 mouth = Vec3.ZERO;
    Vec3 fruit = Vec3.ZERO;

    /** Puno na ang ipinapakita; bago nito ay lumiliit pa ang halimaw. */
    boolean tree() {
        return phase.ordinal() > Phase.GROWING.ordinal() || phase == Phase.GROWING && phaseTime > TenrootRenderer.SHRINK;
    }
}
