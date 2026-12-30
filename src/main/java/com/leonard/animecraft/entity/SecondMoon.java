package com.leonard.animecraft.entity;

import com.leonard.animecraft.Animecraft;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** Pangalawang buwan sa Overworld: ang puntod ng naiselyong Ascended Pale Empress. Naka-save sa mundo at kita ng lahat. */
public final class SecondMoon {
    private static final float FADE_TICKS = 80;

    /** Oras ng mundo kung kailan ito lilitaw. */
    public static final AttachmentType<Long> SINCE = AttachmentRegistry.create(Animecraft.id("second_moon"),
            builder -> builder.persistent(Codec.LONG).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

    private SecondMoon() {
    }

    /** Kailangang nakarehistro na bago may sumali sa mundo. */
    public static void initialize() {
    }

    /** Isa lang kahit ilan ang iselyo. */
    static void raise(MinecraftServer server, int delay) {
        Level overworld = server.overworld();
        if (!overworld.hasAttached(SINCE)) {
            overworld.setAttached(SINCE, overworld.getGameTime() + delay);
        }
    }

    /** 0 = wala, 1 = buong liwanag. */
    public static float brightness(Level level, float partialTick) {
        Long since = level.getAttached(SINCE);
        return since == null ? 0 : Mth.clamp((level.getGameTime() - since + partialTick) / FADE_TICKS, 0, 1);
    }
}
