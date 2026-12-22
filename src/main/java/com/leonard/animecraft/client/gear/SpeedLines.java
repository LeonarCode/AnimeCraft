package com.leonard.animecraft.client.gear;

import com.leonard.animecraft.Animecraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Mga guhit ng bilis sa gilid ng screen, gaya sa anime. Nawawala kapag 0 ang "FOV Effects". */
public final class SpeedLines {
    private static final int FRAMES = 3;
    private static final float START = 0.4F; // bahagi ng max speed bago lumitaw ang mga guhit

    private SpeedLines() {
    }

    public static void initialize() {
        HudElementRegistry.addFirst(Animecraft.id("speed_lines"), SpeedLines::extract);
    }

    private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        float speed = GearVisuals.speedFactor(delta.getGameTimeDeltaPartialTick(false));
        float strength = (speed - START) / (1.0F - START) * GearVisuals.effectScale();
        if (client.player == null || strength <= 0.0F) {
            return;
        }
        int alpha = (int) (Math.min(1.0F, strength) * 190);
        Identifier frame = Animecraft.id("textures/gui/speed_lines_" + (client.player.tickCount / 2 % FRAMES) + ".png");
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        graphics.blit(RenderPipelines.GUI_TEXTURED, frame, 0, 0, 0.0F, 0.0F, width, height, width, height,
                alpha << 24 | 0xFFFFFF);
    }
}
