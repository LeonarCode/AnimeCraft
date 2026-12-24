package com.leonard.animecraft.titan;

import com.leonard.animecraft.entity.StonehideTitanEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Iisang tingin sa lahat ng tinutugis ng Sky Corps: ang Stonehide at ang player na nag-titan. */
public final class Titans {
    private Titans() {
    }

    /** Hindi kasama ang creative at spectator: hindi naman sila matatamaan. */
    public static boolean isPrey(LivingEntity entity) {
        return entity != null && entity.isAlive() && (entity instanceof StonehideTitanEntity
                || entity instanceof Player player && TitanShift.isShifted(player) && player.canBeSeenAsEnemy());
    }

    public static Vec3 facing(LivingEntity titan, float partialTick) {
        return Vec3.directionFromRotation(0, Mth.rotLerp(partialTick, titan.yBodyRotO, titan.yBodyRot));
    }

    /** Ang kahinaan: umiilaw na core sa likod ng Stonehide, batok naman sa player. */
    public static Vec3 weakPoint(LivingEntity titan, float partialTick) {
        if (titan instanceof StonehideTitanEntity stonehide) {
            return stonehide.corePosition(partialTick);
        }
        double height = titan.getBbHeight();
        return titan.getPosition(partialTick).add(0, height * 0.84, 0).subtract(facing(titan, partialTick).scale(height * 0.05));
    }
}
