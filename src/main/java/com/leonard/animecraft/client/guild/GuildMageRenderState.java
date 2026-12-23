package com.leonard.animecraft.client.guild;

import com.leonard.animecraft.entity.MagicElement;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.phys.Vec3;

public class GuildMageRenderState extends HumanoidRenderState {
    public float cast;
    public MagicElement element = MagicElement.FIRE;
    public Vec3 look = Vec3.ZERO;
    public Vec3 circle = Vec3.ZERO;
}
