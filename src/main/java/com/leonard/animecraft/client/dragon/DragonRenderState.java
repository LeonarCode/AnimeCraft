package com.leonard.animecraft.client.dragon;

import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class DragonRenderState extends LivingEntityRenderState {
    static final int SEGMENTS = 24;
    /** Kurba ng mahabang katawan, kaugnay ng naunang bahagi (radians). */
    final float[] bendYaw = new float[SEGMENTS];
    final float[] bendPitch = new float[SEGMENTS];
    Attack attack = Attack.NONE;
    float attackTime;
    float pitch;
    float roll;
    float rest;
    float carry;
    boolean sitting;
    float jaw;
    /** Kaugnay ng posisyon ng dragon. */
    Vec3 mouth = Vec3.ZERO;
    Vec3 line = Vec3.ZERO;
    double reach;
    List<Vec3> trail = List.of();
}
