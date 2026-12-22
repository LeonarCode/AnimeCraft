package com.leonard.animecraft.gear;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Purong math ng Vertical Gear: galaw at damage. Walang binabasa o binabagong mundo dito,
 * kaya nasusubok ito nang hindi binubuksan ang laro. Blocks bawat tick ang unit ng bilis.
 */
public final class GearPhysics {
    public static final double MAX_SPEED = 2.4;
    public static final double MIN_HIT_SPEED = 0.4;

    private static final double GRAVITY = 0.06;
    private static final double DRAG = 0.985;
    private static final double SINGLE_PULL = 0.16;
    private static final double DOUBLE_PULL = 0.11; // bawat cable kapag dalawa ang nakakabit
    private static final double BOOST = 0.09;
    private static final double SLACK_DISTANCE = 2.5; // maluwag na ang cable kapag ganito kalapit
    private static final float MIN_DAMAGE = 6.0F;
    private static final float MAX_DAMAGE = 20.0F;
    private static final double HIT_REACH = 1.0;

    private GearPhysics() {
    }

    /** Bilis para sa susunod na tick. Dinadagdagan lang ang dating bilis para manatili ang momentum. */
    public static Vec3 step(Vec3 velocity, Vec3 pos, List<Vec3> anchors, Vec3 look, boolean boost) {
        List<Vec3> taut = anchors.stream()
                .filter(anchor -> isTaut(pos, anchor))
                .map(anchor -> anchor.subtract(pos).normalize())
                .toList();

        Vec3 next = velocity.add(0, -GRAVITY, 0);
        double pull = taut.size() > 1 ? DOUBLE_PULL : SINGLE_PULL;
        for (Vec3 direction : taut) {
            next = next.add(direction.scale(pull));
        }
        if (boost) {
            next = next.add(look.scale(BOOST));
        }
        // Hindi humahaba ang cable: tanggalin lang ang bilis na palayo. Ito ang gumagawa ng swing.
        for (Vec3 direction : taut) {
            double toward = next.dot(direction);
            if (toward < 0) {
                next = next.subtract(direction.scale(toward));
            }
        }
        next = next.scale(DRAG);
        double speed = next.length();
        return speed > MAX_SPEED ? next.scale(MAX_SPEED / speed) : next;
    }

    /** Humihila lang ang cable kapag may layo pa sa kinapitan. */
    public static boolean isTaut(Vec3 pos, Vec3 anchor) {
        return pos.distanceTo(anchor) > SLACK_DISTANCE;
    }

    public static float damageFor(double speed) {
        if (speed < MIN_HIT_SPEED) {
            return 0.0F;
        }
        double t = Math.min(1.0, (speed - MIN_HIT_SPEED) / (MAX_SPEED - MIN_HIT_SPEED));
        return (float) (MIN_DAMAGE + t * (MAX_DAMAGE - MIN_DAMAGE));
    }

    /** True kung dumaan ang mismong landas (hindi lang ang malaking kahon nito) malapit sa box. */
    public static boolean crosses(Vec3 from, Vec3 to, AABB box) {
        AABB reach = box.inflate(HIT_REACH);
        return reach.contains(from) || reach.clip(from, to).isPresent();
    }
}
