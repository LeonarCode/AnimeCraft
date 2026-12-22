package com.leonard.animecraft.client.gear;

import com.leonard.animecraft.gear.GearHands;
import com.leonard.animecraft.gear.GearPhysics;
import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.gear.GearState;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** Anime na itsura ng lipad: hilig ng katawan, gas, hangin, at galaw ng camera. Walang epekto sa laro. */
public final class GearVisuals {
    /** 0 = nakatayo, 1 = buong hilig. Inilalagay sa render state para mabasa ng model. */
    public static final RenderStateDataKey<Float> LEAN = RenderStateDataKey.create(() -> "animecraft gear lean");

    private static final double FULL_LEAN_SPEED = 1.1;
    private static final double GAS_SPEED = 0.6;
    private static final float MAX_ROLL_DEGREES = 11.0F;

    private static final Map<Player, Smooth> LEANS = new WeakHashMap<>();
    private static final Map<Player, Integer> CABLE_COUNTS = new WeakHashMap<>();
    private static final Smooth ROLL = new Smooth();
    private static final Smooth SPEED = new Smooth();
    private static GearWindSound wind;

    private GearVisuals() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(GearVisuals::tick);
    }

    public static float lean(Player player, float partialTick) {
        Smooth lean = LEANS.get(player);
        return lean == null ? 0.0F : lean.at(partialTick);
    }

    /** 0 hanggang 1, batay sa bilis ng sariling player habang gamit ang gear. */
    public static float speedFactor(float partialTick) {
        return SPEED.at(partialTick);
    }

    /** Tagilid ng camera papunta sa panig ng cable. Sumusunod sa "FOV Effects" ng laro. */
    public static float rollDegrees(float partialTick) {
        return ROLL.at(partialTick) * effectScale();
    }

    public static float effectScale() {
        return Minecraft.getInstance().options.fovEffectScale().get().floatValue();
    }

    private static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            LEANS.clear();
            CABLE_COUNTS.clear();
            ROLL.reset();
            SPEED.reset();
            wind = null;
            return;
        }
        if (client.isPaused()) {
            return;
        }
        for (AbstractClientPlayer player : client.level.players()) {
            tickPlayer(client, player);
        }
        tickOwnEffects(client);
    }

    private static void tickPlayer(Minecraft client, AbstractClientPlayer player) {
        GearState state = GearServer.state(player);
        Vec3 velocity = player == client.player ? player.getDeltaMovement()
                : player.position().subtract(player.xo, player.yo, player.zo);
        double speed = velocity.length();
        boolean flying = GearHands.bladesDrawn(player) && !player.onGround()
                && (player == client.player ? GearFlight.isFlying() : state.attached() || speed > GAS_SPEED);
        LEANS.computeIfAbsent(player, key -> new Smooth())
                .toward(flying ? (float) Math.min(1.0, 0.25 + speed / FULL_LEAN_SPEED) : 0.0F, 0.3F);

        Integer before = CABLE_COUNTS.put(player, state.cables().size());
        if (before != null && state.cables().size() > before) {
            gas(player, player.getLookAngle(), 4, 0.08);
        }
        boolean boosting = player == client.player && GearFlight.isBoosting();
        if (boosting) {
            gas(player, player.getLookAngle(), 5, 0.45);
        } else if (flying && state.attached() && speed > GAS_SPEED) {
            gas(player, velocity.normalize(), 2, 0.12);
        }
    }

    /** Buga ng gas mula sa likod ng baywang, pasalungat sa direksyon ng lipad. */
    private static void gas(Player player, Vec3 direction, int count, double force) {
        RandomSource random = player.getRandom();
        Vec3 back = Vec3.directionFromRotation(0, player.yBodyRot).scale(-0.45);
        Vec3 from = player.position().add(back.x, player.getBbHeight() * 0.5, back.z);
        // Sa third person, dumadaan ang camera sa mismong bakas ng usok at natatakpan ang tanaw,
        // kaya sa magkabilang gilid lumalabas ang gas, mas maliit at mas maikli ang buhay.
        Minecraft client = Minecraft.getInstance();
        boolean inCameraPath = player == client.player && client.options.getCameraType() == CameraType.THIRD_PERSON_BACK;
        Vec3 side = Vec3.directionFromRotation(0, player.yBodyRot + 90);
        for (int i = 0; i < count; i++) {
            Vec3 exit = inCameraPath ? from.add(side.scale(i % 2 == 0 ? 0.9 : -0.9)) : from;
            Vec3 push = direction.scale(-force).offsetRandom(random, 0.12F);
            Particle puff = client.particleEngine.createParticle(i % 3 == 0 ? ParticleTypes.POOF : ParticleTypes.CLOUD,
                    exit.x + random.nextGaussian() * 0.08, exit.y + random.nextGaussian() * 0.08,
                    exit.z + random.nextGaussian() * 0.08, push.x, push.y, push.z);
            if (puff != null) {
                puff.scale(inCameraPath ? 0.3F : 0.6F);
                if (inCameraPath) {
                    puff.setLifetime(2);
                }
            }
        }
    }

    private static void tickOwnEffects(Minecraft client) {
        var player = client.player;
        boolean flying = GearFlight.isFlying();
        double speed = flying ? player.getDeltaMovement().length() / GearPhysics.MAX_SPEED : 0.0;
        SPEED.toward((float) Math.min(1.0, speed), 0.35F);

        float roll = 0.0F;
        if (flying) {
            Vec3 right = Vec3.directionFromRotation(0, player.getYRot() + 90);
            for (Vec3 anchor : GearServer.state(player).anchors()) {
                roll += (float) anchor.subtract(player.position()).normalize().dot(right);
            }
        }
        ROLL.toward(Mth.clamp(roll, -1.0F, 1.0F) * MAX_ROLL_DEGREES, 0.15F);

        if (GearFlight.isBoosting() && player.tickCount % 3 == 0) {
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 1.7F, false);
        }
        if (flying && (wind == null || wind.isStopped())) {
            wind = new GearWindSound(player);
            client.getSoundManager().play(wind);
        }
    }

    /** Halagang unti-unting lumalapit sa target, para walang biglang talon sa screen. */
    private static final class Smooth {
        private float previous;
        private float current;

        private void toward(float target, float rate) {
            previous = current;
            current += (target - current) * rate;
            if (Math.abs(current) < 0.001F && target == 0.0F) {
                current = 0.0F;
            }
        }

        private float at(float partialTick) {
            return Mth.lerp(partialTick, previous, current);
        }

        private void reset() {
            previous = 0.0F;
            current = 0.0F;
        }
    }
}
