package com.leonard.animecraft.client.sword;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.sword.SwordFxPayload;
import com.leonard.animecraft.sword.SwordFxPayload.Kind;
import com.leonard.animecraft.sword.SwordMove;
import com.leonard.animecraft.sword.SwordStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Tumatanggap ng SwordFxPayload at gumuguhit ng bawat hiwa at move. Dito rin ang galaw ng sariling player sa dash. */
public final class SwordVfx {
    private static final float SWEEP_TICKS = 3.0F;
    private static final float FADE_TICKS = 5.0F;
    private static final DustParticleOptions RED = new DustParticleOptions(0xE00820, 1.4F);
    private static final DustParticleOptions PURPLE = new DustParticleOptions(0xA83CFF, 1.0F);
    private static final DustParticleOptions YELLOW = new DustParticleOptions(0xFFD21E, 0.9F);
    private static final DustParticleOptions BLACK = new DustParticleOptions(0x100206, 1.8F);

    private static final class Fx {
        private final SwordFxPayload data;
        private final Vec3 forward;
        private final long seed;
        private final List<Vec3> trail = new ArrayList<>(); // gitna ng player bawat tick, mula sa simula
        private int age;

        private Fx(SwordFxPayload data, long seed) {
            this.data = data;
            this.forward = Vec3.directionFromRotation(data.pitch(), data.yaw());
            this.seed = seed;
        }

        private int lifetime() {
            return switch (data.kind()) {
                case SLASH_1, SLASH_2, SLASH_3 -> (int) (SWEEP_TICKS + FADE_TICKS) + 1;
                case WINDUP -> data.style().windup + 6; // napapalitan ng LAUNCH bago ito maubos
                case WAVE -> flightTicks() + 4;
                case IMPACT -> 9;
                case LAUNCH -> switch (data.style()) {
                    case GETSUGA, FLAME -> Math.max(flightTicks() + 4, 13);
                    case WATER -> SwordMove.DRAGON_TICKS + 8;
                    case LIGHTNING -> SwordMove.BURST_TICK + 6;
                    case HAGOROMO -> SwordMove.THROW_MAX_TICKS + 2; // tinatapos ng IMPACT sa paglapag
                    case FLASH -> FlashShapes.TICKS;
                };
            };
        }

        private double speed() {
            return data.kind() == Kind.WAVE ? SwordMove.WAVE_SPEED
                    : data.style() == SwordStyle.FLAME ? SwordMove.TIGER_SPEED : SwordMove.GETSUGA_SPEED;
        }

        private int flightTicks() {
            return (int) Math.ceil(data.length() / speed());
        }

        private Vec3 trailAt(float time) {
            if (trail.isEmpty()) {
                return data.origin();
            }
            float t = Mth.clamp(time, 0, trail.size() - 1);
            int i = (int) t;
            return trail.get(i).lerp(trail.get(Math.min(trail.size() - 1, i + 1)), t - i);
        }
    }

    private static final List<Fx> ACTIVE = new ArrayList<>();

    private SwordVfx() {
    }

    public static void initialize() {
        ClientPlayNetworking.registerGlobalReceiver(SwordFxPayload.TYPE, (payload, context) -> {
            if (payload.kind() == Kind.LAUNCH) {
                ACTIVE.removeIf(fx -> fx.data.kind() == Kind.WINDUP && fx.data.entityId() == payload.entityId());
            }
            if (payload.kind() == Kind.IMPACT) {
                ACTIVE.removeIf(fx -> isThrow(fx) && fx.data.entityId() == payload.entityId());
            }
            ACTIVE.add(new Fx(payload, context.client().level.getRandom().nextLong()));
        });
        ClientTickEvents.START_CLIENT_TICK.register(SwordVfx::movePlayer);
        ClientTickEvents.END_CLIENT_TICK.register(SwordVfx::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(SwordVfx::render);
    }

    /** Client ang may kontrol sa posisyon ng sariling player, kaya dito ang dash: makinis at sinusunod ang mga pader. */
    private static void movePlayer(Minecraft client) {
        if (client.player == null || client.isPaused() || client.player.isPassenger()) {
            return;
        }
        for (Fx fx : ACTIVE) {
            if (fx.data.kind() != Kind.LAUNCH || fx.data.entityId() != client.player.getId()) {
                continue;
            }
            boolean dragon = fx.data.style() == SwordStyle.WATER;
            int duration = dragon ? SwordMove.DRAGON_TICKS : fx.data.style() == SwordStyle.LIGHTNING ? SwordMove.DASH_TICKS : 0;
            if (fx.age < duration) {
                client.player.setDeltaMovement(fx.forward.scale(dragon ? SwordMove.DRAGON_SPEED : SwordMove.DASH_SPEED));
            } else if (duration > 0 && fx.age == duration) {
                client.player.setDeltaMovement(fx.forward.scale(0.25)); // preno sa dulo
            }
        }
    }

    private static void tick(Minecraft client) {
        if (client.level == null) {
            ACTIVE.clear();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        for (Fx fx : ACTIVE) {
            Entity entity = client.level.getEntity(fx.data.entityId());
            if (entity != null) {
                fx.trail.add(entity.getBoundingBox().getCenter());
            }
            particles(client.level, fx);
            fx.age++;
        }
        ACTIVE.removeIf(fx -> fx.age > fx.lifetime());
    }

    private static boolean isThrow(Fx fx) {
        return fx.data.kind() == Kind.LAUNCH && fx.data.style() == SwordStyle.HAGOROMO;
    }

    /** Nasa ere ang Hagoromo Blade ng player, kaya wala dapat ito sa kamay. */
    public static boolean isThrown(Player player) {
        return player != null && player.isAlive()
                && ACTIVE.stream().anyMatch(fx -> isThrow(fx) && fx.data.entityId() == player.getId());
    }

    // --- Pose ---

    public static SwordPose pose(Player player, float partialTick) {
        for (Fx fx : ACTIVE) {
            if (fx.data.entityId() != player.getId() || fx.data.style() == SwordStyle.FLASH) {
                continue; // karaniwang swing ang galaw ng kunai
            }
            float time = fx.age + partialTick;
            if (fx.data.style() == SwordStyle.HAGOROMO && fx.data.kind() == Kind.WINDUP) {
                return SwordPose.javelin(time);
            }
            if (isThrow(fx)) {
                return SwordPose.thrown(time);
            }
            boolean overhead = fx.data.style() == SwordStyle.GETSUGA || fx.data.style() == SwordStyle.FLAME;
            if (fx.data.kind() == Kind.WINDUP) {
                return overhead ? SwordPose.raise(time) : SwordPose.drawBack(time);
            }
            if (fx.data.kind() == Kind.LAUNCH) {
                return overhead ? SwordPose.swingDown(time)
                        : fx.data.style() == SwordStyle.WATER ? SwordPose.whirl(time, SwordMove.DRAGON_TICKS)
                        : SwordPose.thrust(time);
            }
        }
        return SwordPose.NONE;
    }

    // --- Particles ---

    private static void particles(ClientLevel level, Fx fx) {
        RandomSource random = level.getRandom();
        SwordStyle style = fx.data.style();
        Vec3 here = fx.trailAt(fx.age);
        switch (fx.data.kind()) {
            case SLASH_1, SLASH_2, SLASH_3 -> {
                if (fx.age < 4) {
                    for (int i = 0; i < 5; i++) {
                        Vec3 out = Vec3.directionFromRotation(fx.data.pitch() + (random.nextFloat() - 0.5F) * 30,
                                fx.data.yaw() + (random.nextFloat() - 0.5F) * 130);
                        spawn(level, particle(style, random), fx.data.origin().add(out.scale(2.6 + random.nextDouble())),
                                out.scale(0.12));
                    }
                }
            }
            case WINDUP -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 offset = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.8, random.nextGaussian()).normalize().scale(1.8);
                    spawn(level, particle(style, random), here.add(offset), offset.scale(-0.1));
                }
            }
            case WAVE, LAUNCH -> {
                if (style == SwordStyle.FLASH) {
                    for (int i = 0; i < 8 && fx.age < 3 && fx.data.length() > 6; i++) { // sa dinaanan, malayo sa camera sa dulo
                        spawn(level, YELLOW, fx.data.origin().add(fx.forward.scale(random.nextDouble() * (fx.data.length() - 6)))
                                .add(random.nextGaussian() * 0.3, 1 + random.nextGaussian() * 0.5, random.nextGaussian() * 0.3), Vec3.ZERO);
                    }
                    return;
                }
                if (isThrow(fx)) {
                    Vec3 pos = SwordMove.thrownAt(fx.data.origin(), fx.forward, fx.age);
                    for (int i = 0; i < 4 && fx.age > 1; i++) { // wala muna habang nasa tapat pa ng mata
                        spawn(level, particle(style, random), pos.add(random.nextGaussian() * 0.25,
                                random.nextGaussian() * 0.25, random.nextGaussian() * 0.25), Vec3.ZERO);
                    }
                    return;
                }
                if (style == SwordStyle.WATER || style == SwordStyle.LIGHTNING) {
                    if (fx.age < SwordMove.DRAGON_TICKS && (style == SwordStyle.WATER || fx.age < 8)) {
                        for (int i = 0; i < 6; i++) {
                            spawn(level, particle(style, random), here.add(random.nextGaussian() * 1.3,
                                    random.nextGaussian() * 0.8, random.nextGaussian() * 1.3), Vec3.ZERO);
                        }
                    }
                } else if (fx.age * fx.speed() < fx.data.length()) {
                    Vec3 pos = fx.data.origin().add(fx.forward.scale(fx.age * fx.speed()));
                    double spread = fx.data.kind() == Kind.WAVE ? 0.5 : 1.0;
                    for (int i = 0; i < 8; i++) {
                        spawn(level, particle(style, random), pos.add(random.nextGaussian() * spread,
                                random.nextGaussian() * spread * 0.7, random.nextGaussian() * spread), fx.forward.scale(0.05));
                    }
                }
            }
            case IMPACT -> {
                if (fx.age == 0) {
                    if (style == SwordStyle.FLAME) {
                        level.addParticle(ParticleTypes.EXPLOSION, fx.data.origin().x, fx.data.origin().y, fx.data.origin().z, 0, 0, 0);
                    }
                    for (int i = 0; i < (style == SwordStyle.FLAME ? 60 : 25); i++) {
                        Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(0.18);
                        spawn(level, particle(style, random), fx.data.origin().add(out), out);
                    }
                }
            }
        }
    }

    private static ParticleOptions particle(SwordStyle style, RandomSource random) {
        return switch (style) {
            case GETSUGA -> random.nextInt(3) == 0 ? RED : BLACK;
            case WATER -> random.nextInt(3) == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH;
            case FLAME -> random.nextInt(8) == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case HAGOROMO -> random.nextInt(4) == 0 ? ParticleTypes.ELECTRIC_SPARK : PURPLE;
            case FLASH -> YELLOW;
        };
    }

    private static void spawn(ClientLevel level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    // --- Pagguhit ---

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || ACTIVE.isEmpty()) {
            return;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = context.poseStack();
        Vec3 camera = context.levelState().cameraRenderState.pos;
        SubmitNodeCollector out = context.submitNodeCollector();
        for (Fx fx : ACTIVE) {
            Entity entity = client.level.getEntity(fx.data.entityId());
            float time = fx.age + partialTick;
            boolean firstPerson = entity == client.player && client.options.getCameraType().isFirstPerson();
            poseStack.pushPose();
            poseStack.translate(-camera.x, -camera.y, -camera.z);
            switch (fx.data.kind()) {
                case SLASH_1, SLASH_2, SLASH_3 -> slash(out, poseStack, fx, entity, time, partialTick);
                case WINDUP -> windup(out, poseStack, fx, entity, time, partialTick, firstPerson);
                case WAVE -> getsuga(out, poseStack, fx, time, 1.5F);
                case IMPACT -> impact(out, poseStack, fx, time);
                case LAUNCH -> {
                    switch (fx.data.style()) {
                        case GETSUGA -> getsuga(out, poseStack, fx, time, 4.0F);
                        case FLAME -> tiger(out, poseStack, fx, time);
                        case WATER -> dragon(out, poseStack, fx, entity, time, partialTick, firstPerson);
                        case LIGHTNING -> thrust(out, poseStack, fx, entity, time, partialTick, firstPerson);
                        case HAGOROMO -> thrownSword(client, out, poseStack, fx, time);
                        case FLASH -> flash(out, poseStack, fx, entity, time, partialTick, firstPerson);
                    }
                }
            }
            poseStack.popPose();
        }
    }

    /** Pumuputi ang purple at dilaw kapag idinagdag sa maliwanag na langit, kaya karaniwang blending ang gamit nila. */
    private static RenderType energy(Fx fx) {
        return fx.data.style() == SwordStyle.HAGOROMO || fx.data.style() == SwordStyle.FLASH
                ? RenderTypes.debugQuads() : RenderTypes.lightning();
    }

    private static void face(PoseStack poseStack, Vec3 pos, float yaw, float pitch) {
        poseStack.translate(pos.x, pos.y, pos.z);
        poseStack.rotateDegrees(Axis.YP, -yaw);
        poseStack.rotateDegrees(Axis.XP, pitch);
    }

    private static void slash(SubmitNodeCollector out, PoseStack poseStack, Fx fx, Entity entity, float time, float partialTick) {
        SwordStyle style = fx.data.style();
        float sweep = SwordPose.ease(time / SWEEP_TICKS);
        float alpha = Mth.clamp(1 - (time - SWEEP_TICKS) / FADE_TICKS, 0, 1);
        if (alpha <= 0) {
            return;
        }
        boolean wheel = style == SwordStyle.WATER && fx.data.kind() == Kind.SLASH_3; // Water Wheel: buong ikot
        float half = (float) Math.toRadians(wheel ? 175 : 82);
        // Una: kanan pakaliwa. Pangalawa: pabalik. Pangatlo: mula itaas pababa.
        float roll = switch (fx.data.kind()) {
            case SLASH_1 -> 24;
            case SLASH_2 -> 156;
            default -> wheel ? 14 : 112;
        };
        float head = Mth.lerp(sweep, -half, half);
        float tail = Mth.lerp((1 - alpha) * 0.7F, -half, half);
        float radius = 3.0F + Math.min(time, 8) * 0.06F;
        // Baligtad ang kono kapag nakabaligtad ang ikot, para laging nasa ilalim ng tingin ang loob ng hiwa.
        float slope = fx.data.kind() == Kind.SLASH_2 ? -0.7F : 0.7F;
        Vec3 eye = entity == null ? fx.data.origin() : entity.getEyePosition(partialTick);
        long flicker = fx.seed + (int) time;

        poseStack.pushPose();
        face(poseStack, eye.subtract(0, 0.3, 0), fx.data.yaw(), fx.data.pitch());
        poseStack.rotateDegrees(Axis.ZP, roll);
        out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                SwordShapes.crescent(pose, buffer, style, tail, head, radius, 1.35F, slope, alpha, time, false));
        out.submitCustomGeometry(poseStack, energy(fx), (pose, buffer) -> {
            SwordShapes.crescentGlow(pose, buffer, style, tail, head, radius, 1.35F, slope, alpha * 0.8F, false);
            if (style.electric()) {
                RandomSource random = RandomSource.create(flicker);
                for (int i = 0; i < 5; i++) {
                    float from = Mth.lerp(random.nextFloat(), tail, head);
                    float to = Mth.lerp(random.nextFloat(), tail, head);
                    SwordShapes.bolt(pose, buffer, fx.data.style(), arc(from, radius), arc(to, radius + 0.3F), 0.13, 0.022F, alpha, random);
                }
            }
        });
        poseStack.popPose();
    }

    private static Vec3 arc(float angle, float radius) {
        return new Vec3(Math.sin(angle) * radius, 0, Math.cos(angle) * radius);
    }

    /** Naiipon ang enerhiya sa talim habang naghahanda. */
    private static void windup(SubmitNodeCollector out, PoseStack poseStack, Fx fx, Entity entity, float time,
                               float partialTick, boolean firstPerson) {
        if (entity == null) {
            return;
        }
        SwordStyle style = fx.data.style();
        boolean overhead = style == SwordStyle.GETSUGA || style == SwordStyle.FLAME || style == SwordStyle.HAGOROMO;
        float charge = Math.min(1, time / style.windup);
        long flicker = fx.seed + (int) time;
        poseStack.pushPose();
        face(poseStack, entity.getEyePosition(partialTick), entity.getViewYRot(partialTick), firstPerson ? entity.getViewXRot(partialTick) : 0);
        // First person: sa talim na hawak sa kanan. Third person: sa espadang nakataas o nakaatras.
        Vec3 hilt = firstPerson ? new Vec3(-0.85, -0.5, 1.5) : overhead ? new Vec3(-0.35, 0.4, 0.1) : new Vec3(-0.5, -0.8, -0.1);
        Vec3 tip = firstPerson ? new Vec3(-0.65, 0.45, 1.9) : overhead ? new Vec3(-0.3, 1.3, -0.15) : new Vec3(-0.5, -1.0, -1.0);
        out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                SwordShapes.aura(pose, buffer, style, hilt, tip, charge, time, RandomSource.create(fx.seed)));
        out.submitCustomGeometry(poseStack, energy(fx), (pose, buffer) -> {
            int glow = SwordShapes.glowColor(style);
            SwordShapes.glowBeam(pose, buffer, hilt, tip, 0.05F + 0.06F * charge, 0.02F, glow, glow, charge * 0.8F);
            if (style.electric()) {
                RandomSource jag = RandomSource.create(flicker);
                for (int i = 0; i < 6; i++) {
                    Vec3 from = hilt.lerp(tip, jag.nextDouble());
                    Vec3 to = from.add(new Vec3(jag.nextGaussian(), jag.nextGaussian(), jag.nextGaussian()).scale(firstPerson ? 0.35 : 0.7));
                    SwordShapes.bolt(pose, buffer, fx.data.style(), from, to, 0.08, 0.014F, charge, jag);
                }
            }
        });
        poseStack.popPose();
    }

    private static void getsuga(SubmitNodeCollector out, PoseStack poseStack, Fx fx, float time, float size) {
        double distance = Math.min(fx.data.length(), time * fx.speed());
        float over = (float) (time - fx.data.length() / fx.speed());
        float alpha = Mth.clamp(1 - over / 4, 0, 1);
        float grow = size * Mth.lerp(Math.min(1, time / 5), 0.55F, 1.0F);
        poseStack.pushPose();
        face(poseStack, fx.data.origin().add(fx.forward.scale(distance)), fx.data.yaw(), fx.data.pitch());
        poseStack.rotateDegrees(Axis.ZP, size > 2 ? 52 : 128); // pahilis, gaya ng pagbagsak ng espada
        poseStack.translate(0, 0, -grow);
        float half = (float) Math.toRadians(88);
        out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                SwordShapes.crescent(pose, buffer, SwordStyle.GETSUGA, -half, half, grow, grow * 0.6F, 1.0F, alpha, time * 1.5F, true));
        out.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) ->
                SwordShapes.crescentGlow(pose, buffer, SwordStyle.GETSUGA, -half, half, grow, grow * 0.6F, 1.0F, alpha, true));
        poseStack.popPose();
    }

    private static void tiger(SubmitNodeCollector out, PoseStack poseStack, Fx fx, float time) {
        double distance = Math.min(fx.data.length(), time * fx.speed());
        float over = (float) (time - fx.data.length() / fx.speed());
        float alpha = Mth.clamp(1 - over / 3, 0, 1);
        if (alpha <= 0) {
            return;
        }
        float scale = Mth.lerp(SwordPose.ease(time / 4), 0.3F, 1.0F);
        poseStack.pushPose();
        face(poseStack, fx.data.origin().add(fx.forward.scale(distance)).add(0, 0.25, 0), fx.data.yaw(), fx.data.pitch());
        poseStack.scale(scale, scale, scale);
        out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
                (pose, buffer) -> SwordShapes.tiger(pose, buffer, time, alpha));
        poseStack.popPose();
    }

    /** Paikot sa dinaraanan ng player ang dragon: nauuna ang ulo, sumusunod ang katawan. */
    private static void dragon(SubmitNodeCollector out, PoseStack poseStack, Fx fx, Entity entity, float time, float partialTick,
                               boolean firstPerson) {
        float alpha = Mth.clamp((SwordMove.DRAGON_TICKS + 7 - time) / 6, 0, 1) * Math.min(1, time / 2);
        if (entity == null || alpha <= 0) {
            return;
        }
        Vec3 drift = entity.getPosition(partialTick).add(0, entity.getBbHeight() / 2, 0).subtract(fx.trailAt(time - 1));
        List<Vec3> spine = new ArrayList<>();
        for (int i = 0; i <= 44; i++) {
            float at = time - i * 0.42F;
            if (at < -5) {
                break;
            }
            // Itinatama ang pagitan ng naka-record na tick at ng kasalukuyang frame, mas mahina sa buntot.
            spine.add(coil(fx, at, firstPerson).add(drift.scale(Math.max(0, 1 - i * 0.42F))));
        }
        Vec3 heading = spine.get(0).subtract(spine.get(1));
        out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
                (pose, buffer) -> SwordShapes.dragonBody(pose, buffer, spine, alpha));
        poseStack.pushPose();
        poseStack.translate(spine.getFirst().x, spine.getFirst().y, spine.getFirst().z);
        poseStack.rotateDegrees(Axis.YP, (float) Math.toDegrees(Math.atan2(heading.x, heading.z)));
        poseStack.rotateDegrees(Axis.XP, (float) -Math.toDegrees(Math.atan2(heading.y, heading.horizontalDistance())));
        out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
                (pose, buffer) -> SwordShapes.dragonHead(pose, buffer, time, alpha));
        poseStack.popPose();
    }

    /** Sa first person, mas nasa unahan at mas malawak ang ikot para hindi matakpan ang mata. */
    private static Vec3 coil(Fx fx, float at, boolean firstPerson) {
        Vec3 up = Vec3.directionFromRotation(fx.data.pitch() - 90, fx.data.yaw());
        Vec3 side = up.cross(fx.forward);
        double angle = at * 0.42;
        double radius = Mth.lerp(SwordPose.ease((at + 5) / 8), 0.6F, firstPerson ? 2.6F : 1.9F);
        return fx.trailAt(at - 1).add(fx.forward.scale((firstPerson ? 5.0 : 1.6) + Math.min(0, at) * 0.5))
                .add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius * 0.75 + 0.3));
    }

    private static void thrust(SubmitNodeCollector out, PoseStack poseStack, Fx fx, Entity entity, float time, float partialTick,
                               boolean firstPerson) {
        float alpha = Mth.clamp((SwordMove.BURST_TICK + 5 - time) / 6, 0, 1);
        if (entity == null || alpha <= 0) {
            return;
        }
        Vec3 now = entity.getPosition(partialTick).add(0, entity.getBbHeight() / 2, 0);
        Vec3 start = fx.trailAt(0);
        boolean dashing = time < SwordMove.DASH_TICKS + 2;
        long flicker = fx.seed + (int) time;
        out.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> {
            RandomSource random = RandomSource.create(flicker);
            Vec3 end = dashing ? now.add(fx.forward.scale(0.3)) : fx.trailAt(SwordMove.DASH_TICKS + 1);
            for (int i = 0; i < 4 && !(firstPerson && dashing); i++) { // nasa loob ng mata ang bakas kapag first person
                SwordShapes.bolt(pose, buffer, fx.data.style(), start, end, 0.16 + i * 0.06, i == 0 ? 0.05F : 0.02F, alpha, random);
            }
            if (dashing) {
                // Talim ng Chidori sa harap, may kalat na kidlat.
                Vec3 right = fx.forward.cross(Vec3.directionFromRotation(fx.data.pitch() - 90, fx.data.yaw()));
                Vec3 hilt = firstPerson ? now.add(fx.forward.scale(1.1)).add(right.scale(0.55)).add(0, 0.35, 0)
                        : now.add(fx.forward.scale(0.7)).add(right.scale(0.3)).add(0, 0.35, 0);
                Vec3 tip = firstPerson ? now.add(fx.forward.scale(5)).add(0, 0.6, 0) : hilt.add(fx.forward.scale(2.4));
                SwordShapes.glowBeam(pose, buffer, hilt, tip, 0.09F, 0.01F, 0x3C8CFF, 0xFFFFFF, 1);
                for (int i = 0; i < 9; i++) {
                    Vec3 from = hilt.lerp(tip, random.nextDouble());
                    Vec3 to = from.add(random.nextGaussian() * 0.7, random.nextGaussian() * 0.7, random.nextGaussian() * 0.7);
                    SwordShapes.bolt(pose, buffer, fx.data.style(), from, to, 0.1, 0.02F, 1, random);
                }
            }
        });
    }

    /** Ang mismong espada na nakaturo sa lipad, may buntot na purple na kidlat. */
    private static void thrownSword(Minecraft client, SubmitNodeCollector out, PoseStack poseStack, Fx fx, float time) {
        Vec3 tip = SwordMove.thrownAt(fx.data.origin(), fx.forward, time);
        Vec3 heading = SwordMove.thrownAt(fx.data.origin(), fx.forward, time + 0.5).subtract(tip).normalize();
        Vec3 middle = tip.subtract(heading.scale(1.1));
        ItemStackRenderState item = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(item, new ItemStack(ModItems.HAGOROMO_BLADE),
                ItemDisplayContext.NONE, client.level, null, 0);
        poseStack.pushPose();
        poseStack.translate(middle.x, middle.y, middle.z);
        // Pahilis ang talim sa 16x16 na larawan, kaya iyon ang itinatapat sa direksyon ng lipad.
        poseStack.rotate(new Quaternionf().rotationTo(new Vector3f(1, 1, 0), heading.toVector3f()));
        poseStack.scale(1.8F, 1.8F, 1.8F);
        item.submit(poseStack, out, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();

        long flicker = fx.seed + (int) time;
        Vec3 hilt = tip.subtract(heading.scale(2.2));
        Vec3 trail = SwordMove.thrownAt(fx.data.origin(), fx.forward, Math.max(0, time - 3.5F));
        out.submitCustomGeometry(poseStack, energy(fx), (pose, buffer) -> {
            RandomSource random = RandomSource.create(flicker);
            for (int i = 0; i < 3 && trail.distanceToSqr(hilt) > 0.5; i++) {
                SwordShapes.bolt(pose, buffer, fx.data.style(), hilt, trail, 0.1 + i * 0.05, 0.018F, 0.9F, random);
            }
            for (int i = 0; i < 4; i++) {
                Vec3 to = middle.add(random.nextGaussian() * 0.6, random.nextGaussian() * 0.6, random.nextGaussian() * 0.6);
                SwordShapes.bolt(pose, buffer, fx.data.style(), middle.lerp(tip, random.nextDouble()), to, 0.08, 0.011F, 1, random);
            }
        });
    }

    /** Teleport ng kunai: guhit ng liwanag, selyo sa magkabilang dulo, at mga guhit ng bilis sa sariling mata. */
    private static void flash(SubmitNodeCollector out, PoseStack poseStack, Fx fx, Entity entity, float time,
                              float partialTick, boolean firstPerson) {
        Vec3 from = fx.data.origin();
        Vec3 to = from.add(fx.forward.scale(fx.data.length()));
        out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            FlashShapes.seal(pose, buffer, from, time);
            FlashShapes.seal(pose, buffer, to, time);
            if (!firstPerson) {
                FlashShapes.streak(pose, buffer, from.add(0, 1, 0), to.add(0, 1, 0), time, RandomSource.create(fx.seed));
            }
        });
        if (firstPerson) {
            poseStack.pushPose();
            face(poseStack, entity.getEyePosition(partialTick), entity.getViewYRot(partialTick), entity.getViewXRot(partialTick));
            out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                    FlashShapes.rush(pose, buffer, time, RandomSource.create(fx.seed)));
            poseStack.popPose();
        }
    }

    private static void impact(SubmitNodeCollector out, PoseStack poseStack, Fx fx, float time) {
        float alpha = Mth.clamp(1 - time / 8, 0, 1);
        SwordStyle style = fx.data.style();
        long flicker = fx.seed + (int) time;
        Vec3 pos = fx.data.origin();
        out.submitCustomGeometry(poseStack, energy(fx), (pose, buffer) -> {
            RandomSource random = RandomSource.create(style.electric() ? flicker : fx.seed);
            if (style.electric()) {
                SwordShapes.bolt(pose, buffer, fx.data.style(), pos.add(random.nextGaussian(), 7, random.nextGaussian()), pos, 0.25, 0.07F, alpha, random);
                for (int i = 0; i < 9; i++) {
                    Vec3 to = pos.add(random.nextGaussian() * 1.3, random.nextGaussian() * 1.1, random.nextGaussian() * 1.3);
                    SwordShapes.bolt(pose, buffer, fx.data.style(), pos, to, 0.13, 0.03F, alpha, random);
                }
                return;
            }
            float reach = SwordPose.ease(time / 4) * (style == SwordStyle.FLAME ? 3.4F : 2.0F);
            for (int i = 0; i < 26; i++) {
                Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
                float length = 0.6F + random.nextFloat() * 0.6F;
                SwordShapes.glowBeam(pose, buffer, pos.add(direction.scale(reach * 0.35)), pos.add(direction.scale(reach * length)),
                        0.11F, 0, SwordShapes.glowColor(style), style == SwordStyle.FLAME ? 0xFFE08A : 0xFF3048, alpha);
            }
        });
    }
}
