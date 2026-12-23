package com.leonard.animecraft.client.empress;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.phys.Vec3;

public class PaleEmpressRenderState extends HumanoidRenderState {
    public float hair;
    public float aim;
    /** Bilis pasulong at paakyat, para sa galaw ng damit at buhok. */
    public float speed;
    public float brightness = 1;
    public Vec3 hairRoot = Vec3.ZERO;
    /** Gitna ng biktima, kaugnay ng entity; null kapag walang hinahabol ang buhok. */
    public Vec3 victim;
    public float victimWidth;
    public float victimHeight;
}
