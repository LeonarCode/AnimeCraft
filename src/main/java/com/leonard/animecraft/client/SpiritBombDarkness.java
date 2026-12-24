package com.leonard.animecraft.client;

import com.leonard.animecraft.client.eye.EyeVfx;
import com.leonard.animecraft.entity.SpiritBombEntity;
import com.leonard.animecraft.item.SpiritBombItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

import java.util.Set;

/**
 * Pagdilim ng paligid habang nagcha-charge at lumilipad ang Spirit Bomb, at sa mga teknik ng mata. Itsura lang sa client:
 * hinahango sa nakikitang caster o bola, kaya kusang nawawala kahit paano man natapos ang cast,
 * at hindi nagagalaw ang totoong panahon ng mundo.
 */
public final class SpiritBombDarkness {
    private static final double FULL_DISTANCE = 48.0;
    private static final double MAX_DISTANCE = 96.0;
    private static final float DARKEN_PER_TICK = 0.03F;
    private static final float LIGHTEN_PER_TICK = 0.05F;
    private static final float COLOR_DIM = 0.94F;
    private static final float LIGHT_DIM = 0.88F; // may natitirang liwanag para makakita pa rin

    private static final Set<EnvironmentAttribute<?>> COLORS = Set.of(EnvironmentAttributes.SKY_COLOR,
            EnvironmentAttributes.FOG_COLOR, EnvironmentAttributes.WATER_FOG_COLOR,
            EnvironmentAttributes.CLOUD_COLOR, EnvironmentAttributes.SUNRISE_SUNSET_COLOR);

    private static float previous;
    private static float current;

    private SpiritBombDarkness() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(SpiritBombDarkness::tick);
    }

    /** 0 = karaniwang liwanag, 1 = pinakamadilim. */
    public static float level(float partialTick) {
        return Mth.lerp(partialTick, previous, current);
    }

    /** Pinapadilim ang mga kulay ng langit at hamog, at ang liwanag ng araw. Hindi apektado ang mga sulo. */
    public static Object dim(EnvironmentAttribute<?> attribute, Object value, float partialTick) {
        float level = level(partialTick);
        if (level <= 0.0F) {
            return value;
        }
        if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && value instanceof Float light) {
            return light * (1.0F - LIGHT_DIM * level);
        }
        if (!COLORS.contains(attribute)) {
            return value;
        }
        float keep = 1.0F - COLOR_DIM * level;
        return switch (value) {
            case Vector3fc color -> color.mul(keep, new Vector3f());
            case Vector4fc color -> new Vector4f(color.x() * keep, color.y() * keep, color.z() * keep, color.w());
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
        float target = target(client);
        previous = current;
        current = target > current ? Math.min(target, current + DARKEN_PER_TICK)
                : Math.max(target, current - LIGHTEN_PER_TICK);
    }

    private static float target(Minecraft client) {
        Vec3 viewer = client.player.position();
        float target = 0.0F;
        for (AbstractClientPlayer player : client.level.players()) {
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof SpiritBombItem) {
                target = Math.max(target, nearness(viewer, player));
            }
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            // Ang liwanag ng pagsabog mismo ang magbabalik ng araw.
            if (entity instanceof SpiritBombEntity bomb && bomb.phase() != SpiritBombEntity.Phase.BURST) {
                target = Math.max(target, nearness(viewer, entity));
            }
            float eye = EyeVfx.darkness(entity);
            if (eye > 0) {
                target = Math.max(target, eye * nearness(viewer, entity));
            }
        }
        return target;
    }

    private static float nearness(Vec3 viewer, Entity source) {
        double distance = viewer.distanceTo(source.position());
        return (float) Mth.clamp((MAX_DISTANCE - distance) / (MAX_DISTANCE - FULL_DISTANCE), 0.0, 1.0);
    }
}
