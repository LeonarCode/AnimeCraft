package com.leonard.animecraft.client;

import com.leonard.animecraft.item.MoonGodDreamEffects;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/**
 * Pulang gabi ng Moon God Dream para sa mga malapit sa target. Itsura lang sa client, kaya hindi
 * nagbabago ang totoong oras: walang lalabas na mob at walang apektado sa malayo.
 */
public final class MoonDreamSky {
    private static final double DISTANCE = 64.0;
    private static final float FADE_IN = 0.06F;
    private static final float FADE_OUT = 0.08F;

    private static final Vector3fc SKY = new Vector3f(0.09F, 0.005F, 0.02F);
    private static final Vector3fc FOG = new Vector3f(0.20F, 0.015F, 0.03F);
    private static final Vector3fc CLOUD = new Vector3f(0.22F, 0.03F, 0.05F);
    private static final Vector3fc LIGHT = new Vector3f(1.0F, 0.32F, 0.32F);
    private static final float LIGHT_FACTOR = 0.45F;
    private static final float STARS = 0.45F;

    private static float previous;
    private static float current;
    private static float moonYaw;

    private MoonDreamSky() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(MoonDreamSky::tick);
    }

    /** 0 = karaniwang langit, 1 = buong pulang gabi. */
    public static float level(float partialTick) {
        return Mth.lerp(partialTick, previous, current);
    }

    public static float level() {
        return level(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    /** Direksyon ng buwan: nasa likod ng nakakulong na target mula sa nakatingin. */
    public static float moonYaw() {
        return moonYaw;
    }

    public static Object tint(EnvironmentAttribute<?> attribute, Object value, float partialTick) {
        float level = level(partialTick);
        if (level <= 0.0F) {
            return value;
        }
        if (attribute == EnvironmentAttributes.SKY_COLOR) {
            return mix(value, SKY, level);
        } else if (attribute == EnvironmentAttributes.FOG_COLOR) {
            return mix(value, FOG, level);
        } else if (attribute == EnvironmentAttributes.CLOUD_COLOR) {
            return mix(value, CLOUD, level);
        } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR) {
            return mix(value, LIGHT, level);
        } else if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && value instanceof Vector4fc color) {
            return new Vector4f(color.x(), color.y(), color.z(), color.w() * (1.0F - level));
        } else if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && value instanceof Float light) {
            return Mth.lerp(level, light, LIGHT_FACTOR);
        } else if (attribute == EnvironmentAttributes.STAR_BRIGHTNESS && value instanceof Float stars) {
            return Math.max(stars, STARS * level);
        }
        return value;
    }

    private static Object mix(Object value, Vector3fc target, float level) {
        return switch (value) {
            case Vector3fc color -> color.lerp(target, level, new Vector3f());
            case Vector4fc color -> color.lerp(new Vector4f(target, color.w()), level, new Vector4f());
            default -> value;
        };
    }

    private static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            previous = 0.0F;
            current = 0.0F;
            return;
        }
        if (client.isPaused()) {
            return;
        }
        LivingEntity dreamer = nearestDreamer(client);
        if (dreamer != null && current == 0.0F) {
            Vec3 toward = dreamer.position().subtract(client.player.position());
            moonYaw = dreamer == client.player ? client.player.getYRot()
                    : (float) Math.toDegrees(Mth.atan2(-toward.x, toward.z));
        }
        previous = current;
        current = dreamer != null ? Math.min(1.0F, current + FADE_IN) : Math.max(0.0F, current - FADE_OUT);
    }

    private static LivingEntity nearestDreamer(Minecraft client) {
        LivingEntity nearest = null;
        double best = DISTANCE * DISTANCE;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && MoonGodDreamEffects.isDreaming(living)
                    && living.distanceToSqr(client.player) < best) {
                nearest = living;
                best = living.distanceToSqr(client.player);
            }
        }
        return nearest;
    }
}
