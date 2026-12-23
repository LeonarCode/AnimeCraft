package com.leonard.animecraft.client.susanoo;

import com.leonard.animecraft.entity.SusanooEntity.Action;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public class SusanooRenderState extends HumanoidRenderState {
    public Action action = Action.NONE;
    public float actionTime;
    public boolean inTheWay; // third person ng may-ari: nasa pagitan ng camera at ng tinitingnan
    public float aimPitch; // radians, tingin ng may-ari
}
