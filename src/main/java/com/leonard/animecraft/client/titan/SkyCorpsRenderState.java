package com.leonard.animecraft.client.titan;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.phys.Vec3;

public class SkyCorpsRenderState extends HumanoidRenderState {
    public float flight;
    /** Hilig sa gilid kapag lumiliko, sa degrees. */
    public float bank;
    /** Dulo ng cable mula sa posisyon ng sundalo; null kung walang nakakabit. */
    public Vec3 cableEnd;
}
