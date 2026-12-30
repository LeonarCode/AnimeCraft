package com.leonard.animecraft.client;

import com.leonard.animecraft.entity.SupernovaEntity;
import com.leonard.animecraft.item.SupernovaItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/** Kahel na liwanag ng Supernova sa langit, hamog at lupa. Itsura lang sa client, gaya ng SpiritBombDarkness. */
public final class SupernovaGlow {
    private static final double FULL_DISTANCE = 96;
    private static final double MAX_DISTANCE = 192;
    private static final float STEP = 0.03F;
    private static final Vector3fc SKY = new Vector3f(0.78F, 0.27F, 0.06F);
    private static final Vector3fc FOG = new Vector3f(0.95F, 0.45F, 0.14F);
    private static final Vector3fc LIGHT = new Vector3f(1.0F, 0.68F, 0.42F);

    private static float previous;
    private static float current;

    private SupernovaGlow() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(SupernovaGlow::tick);
    }

    /** 0 = karaniwang kulay, 1 = buong kahel. */
    public static float level(float partialTick) {
        return Mth.lerp(partialTick, previous, current);
    }

    public static Object tint(EnvironmentAttribute<?> attribute, Object value, float partialTick) {
        float level = level(partialTick) * 0.8F;
        if (level <= 0) {
            return value;
        }
        if (attribute == EnvironmentAttributes.SKY_COLOR) {
            return mix(value, SKY, level);
        } else if (attribute == EnvironmentAttributes.FOG_COLOR || attribute == EnvironmentAttributes.CLOUD_COLOR) {
            return mix(value, FOG, level);
        } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR) {
            return mix(value, LIGHT, level);
        } else if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && value instanceof Float light) {
            return Math.max(light, 0.8F * level); // maliwanag kahit gabi
        }
        return value;
    }

    private static Object mix(Object value, Vector3fc color, float level) {
        return switch (value) {
            case Vector3fc from -> from.lerp(color, level, new Vector3f());
            case Vector4fc from -> from.lerp(new Vector4f(color, from.w()), level, new Vector4f());
            default -> value;
        };
    }

    private static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            previous = current = 0;
            return;
        }
        if (client.isPaused()) {
            return;
        }
        float target = 0;
        for (AbstractClientPlayer player : client.level.players()) {
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof SupernovaItem) {
                float progress = (float) player.getTicksUsingItem() / SupernovaItem.CHARGE_TICKS;
                target = Math.max(target, Math.min(1, progress * 1.3F) * nearness(client, player));
            }
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof SupernovaEntity nova) {
                target = Math.max(target, nova.fade(0) * nearness(client, nova));
            }
        }
        previous = current;
        current = target > current ? Math.min(target, current + STEP) : Math.max(target, current - STEP);
    }

    private static float nearness(Minecraft client, Entity source) {
        return (float) Mth.clamp((MAX_DISTANCE - client.player.distanceTo(source)) / (MAX_DISTANCE - FULL_DISTANCE), 0, 1);
    }
}
