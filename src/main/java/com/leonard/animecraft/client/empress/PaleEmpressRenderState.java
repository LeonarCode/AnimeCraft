package com.leonard.animecraft.client.empress;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.phys.Vec3;

public class PaleEmpressRenderState extends HumanoidRenderState {
    public float hair;
    public float aim;
    /** Bilis pasulong at paakyat, para sa galaw ng damit at buhok. */
    public float speed;
    public float brightness = 1;
    public boolean ascended;
    /** 0 hanggang 1: pag-iipon ng itim na bola; 0 kapag hindi. */
    public float orb;
    /** Mata ng iginagapos na Tenroot, kaugnay ng entity. */
    public Vec3 captive;
    public Vec3 hairRoot = Vec3.ZERO;
    /** Gitna ng biktima, kaugnay ng entity; null kapag walang hinahabol ang buhok. */
    public Vec3 victim;
    public float victimWidth;
    public float victimHeight;
}
