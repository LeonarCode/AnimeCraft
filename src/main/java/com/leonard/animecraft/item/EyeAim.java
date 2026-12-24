package com.leonard.animecraft.item;

import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Hinahanap ang tinititigan: una ang mismong nasa crosshair, saka ang pinakamalapit dito. Hindi kasama ang mga alaga. */
final class EyeAim {
    private static final double CONE = 0.95;

    private EyeAim() {
    }

    static LivingEntity target(ServerPlayer player, double range, Predicate<LivingEntity> filter) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        List<LivingEntity> seen = SwordServer.targets(player, new AABB(eye, end).inflate(range * 0.35), victim ->
                filter.test(victim) && victim.getBoundingBox().distanceToSqr(eye) <= range * range && player.hasLineOfSight(victim));
        return seen.stream().filter(victim -> victim.getBoundingBox().inflate(0.3).clip(eye, end).isPresent())
                .min(Comparator.comparingDouble(victim -> victim.distanceToSqr(eye)))
                .orElseGet(() -> seen.stream().filter(victim -> dot(victim, eye, look) >= CONE)
                        .max(Comparator.comparingDouble(victim -> dot(victim, eye, look))).orElse(null));
    }

    private static double dot(LivingEntity victim, Vec3 eye, Vec3 look) {
        return victim.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
    }
}
