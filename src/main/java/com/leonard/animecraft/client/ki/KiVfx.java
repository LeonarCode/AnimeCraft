package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.client.eye.EyeVfx;
import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.client.sword.SwordPose;
import com.leonard.animecraft.entity.DivineRepulsionEntity;
import com.leonard.animecraft.entity.DuskLanceEntity;
import com.leonard.animecraft.entity.SpiritBombEntity;
import com.leonard.animecraft.entity.SupernovaEntity;
import com.leonard.animecraft.entity.TurtleWaveEntity;
import com.leonard.animecraft.item.DivineRepulsionItem;
import com.leonard.animecraft.item.DuskLanceItem;
import com.leonard.animecraft.item.GravityTombItem;
import com.leonard.animecraft.item.SpiritBombItem;
import com.leonard.animecraft.item.SupernovaItem;
import com.leonard.animecraft.item.TurtleWaveItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Client na bahagi ng Turtle Wave, Dusk Lance, Spirit Bomb, Supernova at Divine Repulsion: pose, kamay, iniipong bola, at pagyanig ng camera. Dito rin ang galaw ng Gravity Tomb. */
public final class KiVfx {
    /** Puwesto ng dalawang braso sa first person (+x ang palabas ng bawat braso) at ng bola sa pagitan nila. */
    public record View(Vec3 main, Vec3 other, float ball, float time) {
    }

    private static final int THROW_TICKS = 12;
    private static final Map<Integer, TurtleWaveEntity> WAVES = new HashMap<>();
    private static final Map<Integer, DuskLanceEntity> LANCES = new HashMap<>();
    private static final Map<Integer, SpiritBombEntity> BOMBS = new HashMap<>();
    private static final Map<Integer, SupernovaEntity> NOVAS = new HashMap<>();
    private static final Map<Integer, DivineRepulsionEntity> PUSHES = new HashMap<>();
    private static final float PUSH_POSE_TICKS = 20;
    private static final float TOMB_POSE_TICKS = 44;
    private static final float LANCE_POSE_TICKS = 16;
    private static float oldShake;
    private static float shake;

    private KiVfx() {
    }

    public static void initialize() {
        ClientTickEvents.START_CLIENT_TICK.register(KiVfx::brace);
        ClientTickEvents.END_CLIENT_TICK.register(KiVfx::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(KiVfx::render);
    }

    public static boolean isKi(ItemStack stack) {
        return stack.getItem() instanceof TurtleWaveItem || stack.getItem() instanceof DuskLanceItem || stack.getItem() instanceof SpiritBombItem
                || stack.getItem() instanceof SupernovaItem
                || stack.getItem() instanceof DivineRepulsionItem || stack.getItem() instanceof GravityTombItem;
    }

    private static boolean gathering(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof SpiritBombItem;
    }

    /** Matatag ang tayo habang bumubuga; nakalutang kung nasa ere. */
    private static void brace(Minecraft client) {
        if (client.player == null || client.isPaused()) {
            return;
        }
        DivineRepulsionEntity push = repulsion(client.player, 0);
        if (push != null && push.pushTime(0) < DivineRepulsionEntity.PUSH_TICKS) { // nakalutang sa gitna ng alon
            Vec3 velocity = client.player.getDeltaMovement();
            client.player.setDeltaMovement(velocity.x * 0.4, client.player.onGround() ? velocity.y : Math.max(velocity.y, -0.02), velocity.z * 0.4);
            return;
        }
        DuskLanceEntity lance = lance(client.player, 0);
        if (lance != null && lance.released() && lance.phaseTime(0) < 1) { // sipa ng putok
            client.player.setDeltaMovement(client.player.getDeltaMovement().add(lance.direction().scale(-0.35 * lance.power()).multiply(1, 0.3, 1)));
            return;
        }
        TurtleWaveEntity wave = WAVES.get(client.player.getId());
        if (wave == null || wave.isRemoved() || wave.phase() != TurtleWaveEntity.Phase.FIRE) {
            return;
        }
        Vec3 velocity = client.player.getDeltaMovement();
        Vec3 recoil = wave.direction(1).scale(-0.05);
        client.player.setDeltaMovement(velocity.x * 0.3 + recoil.x, client.player.onGround() ? velocity.y : Math.max(velocity.y, -0.02),
                velocity.z * 0.3 + recoil.z);
    }

    private static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            WAVES.clear();
            LANCES.clear();
            BOMBS.clear();
            NOVAS.clear();
            PUSHES.clear();
            oldShake = shake = 0;
            return;
        }
        if (client.isPaused()) {
            return;
        }
        WAVES.clear();
        LANCES.clear();
        BOMBS.clear();
        NOVAS.clear();
        PUSHES.clear();
        float target = 0;
        for (Entity entity : client.level.entitiesForRendering()) {
            float strength = EyeVfx.shake(entity);
            float range = 64;
            if (entity instanceof TurtleWaveEntity wave) {
                if (wave.owner() != null) {
                    WAVES.put(wave.owner().getId(), wave);
                    if (wave.phase() == TurtleWaveEntity.Phase.CHARGE) {
                        debris(client, wave.owner(), Math.min(1, wave.phaseTime(0) / TurtleWaveEntity.FULL_CHARGE));
                    }
                }
                strength = switch (wave.phase()) {
                    case CHARGE -> 0.1F * Math.min(1, wave.phaseTime(0) / TurtleWaveEntity.FULL_CHARGE);
                    case FIRE -> 0.55F * wave.power();
                    case FADE -> 0.2F;
                };
            } else if (entity instanceof DuskLanceEntity lance) {
                float time = lance.phaseTime(0);
                if (lance.owner() != null) {
                    LANCES.put(lance.owner().getId(), lance);
                    if (!lance.released() && time < DuskLanceEntity.SLAM_START) {
                        debris(client, lance.owner(), time / DuskLanceEntity.SLAM_START);
                    }
                }
                if (lance.released()) {
                    strength = 1.8F * lance.power() * Mth.clamp(1 - time / 9, 0, 1);
                } else if (time >= DuskLanceEntity.FULL_CHARGE) {
                    strength = time < DuskLanceEntity.FULL_CHARGE + 3 ? 0.8F : 0.08F;
                } else { // tigil ang yanig bago ang salpukan
                    strength = time < DuskLanceEntity.SLAM_START ? 0.15F * time / DuskLanceEntity.SLAM_START : 0;
                }
            } else if (entity instanceof SpiritBombEntity bomb) {
                if (bomb.getOwner() != null) {
                    BOMBS.put(bomb.getOwner().getId(), bomb);
                }
                strength = switch (bomb.phase()) {
                    case FALL -> 0.15F;
                    case SINK -> 0.7F;
                    case BURST -> 1.4F * Mth.clamp(1 - bomb.phaseTime(0) / SpiritBombEntity.BURST_TICKS, 0, 1);
                };
            } else if (entity instanceof SupernovaEntity nova) {
                if (nova.getOwner() != null) {
                    NOVAS.put(nova.getOwner().getId(), nova);
                }
                range = 160;
                strength = switch (nova.phase()) {
                    case FALL -> 0.2F;
                    case SINK -> 0.8F;
                    case COLLAPSE -> 0;
                    case BURST -> nova.fade(0) * (0.5F + 1.6F * Mth.clamp(1 - nova.phaseTime(0) / 40, 0, 1));
                };
                embers(client, nova);
            } else if (entity instanceof DivineRepulsionEntity push) {
                if (push.caster() instanceof Player caster) {
                    PUSHES.put(caster.getId(), push);
                    if (push.pushTime(0) < 0) {
                        debris(client, caster, push.gather(0));
                    }
                }
                strength = push.pushTime(0) < 0 ? 0.12F * push.gather(0)
                        : 1.7F * Mth.clamp(1 - push.pushTime(0) / (DivineRepulsionEntity.PUSH_TICKS + 8), 0, 1);
            }
            if (strength > 0) {
                target = Math.max(target, strength * (float) Mth.clamp(1.4 - client.player.distanceTo(entity) / range, 0, 1));
            }
        }
        for (Player player : client.level.players()) {
            if (gathering(player)) {
                float progress = (float) player.getTicksUsingItem() / SpiritBombItem.CHARGE_TICKS;
                debris(client, player, progress);
                target = Math.max(target, 0.2F * progress * (float) Mth.clamp(1.4 - client.player.distanceTo(player) / 64, 0, 1));
            } else if (raising(player, 0) >= 0) {
                float progress = (float) player.getTicksUsingItem() / SupernovaItem.CHARGE_TICKS;
                debris(client, player, progress);
                target = Math.max(target, 0.25F * progress * (float) Mth.clamp(1.4 - client.player.distanceTo(player) / 64, 0, 1));
            }
        }
        oldShake = shake;
        shake = Mth.lerp(0.5F, shake, target);
    }

    /** Baga sa paligid ng araw, at apoy at usok sa unahan ng pagsabog. */
    private static void embers(Minecraft client, SupernovaEntity nova) {
        RandomSource random = client.level.getRandom();
        boolean burst = nova.phase() == SupernovaEntity.Phase.BURST;
        if (nova.phase() == SupernovaEntity.Phase.COLLAPSE || burst && nova.fade(0) < 1) {
            return;
        }
        float reach = burst ? nova.front(1) : SupernovaEntity.RADIUS;
        for (int i = 0; i < (burst ? 40 : 10); i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            double lift = burst ? random.nextDouble() * 5 : (random.nextDouble() * 2 - 1) * reach * 0.6;
            client.level.addAlwaysVisibleParticle(i % 4 == 0 ? burst ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.LAVA : ParticleTypes.FLAME, true,
                    nova.getX() + x * reach, nova.getY() + lift, nova.getZ() + z * reach, x * 0.3, 0.1 + random.nextDouble() * 0.2, z * 0.3);
        }
    }

    /** Mga pirasong lupa na umaangat sa paligid dahil sa lakas ng ki. */
    private static void debris(Minecraft client, Player player, float progress) {
        RandomSource random = client.level.getRandom();
        for (int i = 0; i < 1 + (int) (4 * progress); i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 1.5 + random.nextDouble() * 3.5;
            Vec3 at = player.position().add(Math.cos(angle) * distance, 0.1, Math.sin(angle) * distance);
            BlockState ground = client.level.getBlockState(player.getOnPos());
            if (!ground.isAir()) {
                client.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y, at.z, 0, 0.3 + 0.4 * progress, 0);
            }
            client.level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 0, 0.3 + random.nextDouble() * 0.4, 0);
        }
    }

    /** Antas ng pagyanig ng camera, sa degrees. */
    public static float shake(float partialTick) {
        return Mth.lerp(partialTick, oldShake, shake);
    }

    // --- Pose at kamay ---

    private static TurtleWaveEntity wave(Player player) {
        TurtleWaveEntity wave = WAVES.get(player.getId());
        return wave == null || wave.isRemoved() ? null : wave;
    }

    /** Null kapag wala o tapos na ang galaw ng katawan. */
    private static DuskLanceEntity lance(Player player, float partialTick) {
        DuskLanceEntity lance = LANCES.get(player.getId());
        return lance == null || lance.isRemoved() || lance.released() && lance.phaseTime(partialTick) >= LANCE_POSE_TICKS ? null : lance;
    }

    /** 0 = nakabuka ang mga kamay, 1 = magkadikit, kasabay ng pagsara ng mga talim. */
    private static float clasp(DuskLanceEntity lance, float partialTick) {
        return JutsuShapes.ease((lance.phaseTime(partialTick) - DuskLanceEntity.SLAM_START) / (DuskLanceEntity.FULL_CHARGE - DuskLanceEntity.SLAM_START));
    }

    /** Null kapag wala o tapos na ang galaw ng katawan. */
    private static DivineRepulsionEntity repulsion(Player player, float partialTick) {
        DivineRepulsionEntity push = PUSHES.get(player.getId());
        return push == null || push.isRemoved() || push.pushTime(partialTick) >= PUSH_POSE_TICKS ? null : push;
    }

    /** Ticks mula nang simulan ang Gravity Tomb; -1 kapag tapos na ang galaw. */
    private static float tombTime(Player player, float partialTick) {
        float time = EyeVfx.tombTime(player, partialTick);
        return time < TOMB_POSE_TICKS ? time : -1;
    }

    /** Ticks mula nang ihagis ang Spirit Bomb; -1 kapag tapos na ang galaw. */
    private static float thrown(Player player, float partialTick) {
        SpiritBombEntity bomb = BOMBS.get(player.getId());
        float time = bomb == null || bomb.isRemoved() ? THROW_TICKS : bomb.tickCount + partialTick;
        return time < THROW_TICKS ? time : -1;
    }

    /** Ticks ng pag-iipon ng Supernova; -1 kapag hindi nag-iipon. */
    private static float raising(Player player, float partialTick) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof SupernovaItem ? player.getTicksUsingItem() + partialTick : -1;
    }

    /** Ticks mula nang ihagis ang Supernova; -1 kapag tapos na ang galaw. */
    private static float hurled(Player player, float partialTick) {
        SupernovaEntity nova = NOVAS.get(player.getId());
        float time = nova == null || nova.isRemoved() ? THROW_TICKS : nova.tickCount + partialTick;
        return time < THROW_TICKS ? time : -1;
    }

    public static SwordPose pose(Player player, float partialTick) {
        DivineRepulsionEntity push = repulsion(player, partialTick);
        if (push != null) {
            float time = push.pushTime(partialTick);
            if (time < 0) { // magkalapit ang mga palad sa harap ng dibdib
                float t = JutsuShapes.ease(push.gather(partialTick) * 2);
                float shudder = Mth.sin((player.tickCount + partialTick) * 3) * 0.03F;
                return new SwordPose(t, -1.25F + shudder, -0.45F, -1.25F - shudder, 0.45F, 6 * t, 0);
            }
            float open = JutsuShapes.ease(time / 2.5F); // biglang bubuka ang dalawang kamay
            float fade = 1 - JutsuShapes.ease((time - 12) / 8);
            float arm = Mth.lerp(open, -1.25F, -0.35F);
            float side = Mth.lerp(open, -0.45F, 1.5F);
            return new SwordPose(fade, arm, side, arm, -side, Mth.lerp(open, 6, -9) * fade, 0);
        }
        float tomb = tombTime(player, partialTick);
        if (tomb >= 0) { // magkaharap ang mga palad sa bola, saka itataas ito sa langit
            float up = JutsuShapes.ease((tomb - 7) / 4);
            float fade = JutsuShapes.ease(tomb / 4) * (1 - JutsuShapes.ease((tomb - 36) / 8));
            float shudder = Mth.sin(tomb * 2.5F) * 0.03F;
            float arm = Mth.lerp(up, -1.25F, -2.85F);
            float side = Mth.lerp(up, -0.45F, -0.2F);
            return new SwordPose(fade, arm + shudder, side, arm - shudder, -side, Mth.lerp(up, 8, -8) * fade, 0);
        }
        DuskLanceEntity lance = lance(player, partialTick);
        if (lance != null) {
            float time = lance.phaseTime(partialTick);
            float shudder = Mth.sin(time * 3) * 0.03F;
            if (!lance.released()) {
                float t = JutsuShapes.ease(time / 6);
                float close = clasp(lance, partialTick);
                float side = Mth.lerp(close, 0.75F, -0.4F);
                float arm = Mth.lerp(close, -1.15F, -1.35F);
                return new SwordPose(t, arm + shudder, side, arm - shudder, -side, 5 * t, 0);
            }
            // Isang palad ang tumutulak paharap, hawi palikod ang kabila.
            float thrust = JutsuShapes.ease(time / 2);
            float fade = 1 - JutsuShapes.ease((time - 9) / 7);
            return mirror(new SwordPose(fade, Mth.lerp(thrust, -1.35F, -1.57F), Mth.lerp(thrust, -0.4F, 0), Mth.lerp(thrust, -1.35F, 0.7F),
                    Mth.lerp(thrust, 0.4F, -0.35F), 10 * fade, -18 * thrust * fade), player.getMainArm() == HumanoidArm.LEFT);
        }
        TurtleWaveEntity wave = wave(player);
        if (wave != null) {
            float time = wave.phaseTime(partialTick);
            float shudder = Mth.sin(time * 3) * 0.03F;
            boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
            return switch (wave.phase()) {
                // Nakatalikod nang bahagya, magkatapat ang mga palad sa tagiliran.
                case CHARGE -> {
                    float t = JutsuShapes.ease(time / 6);
                    yield mirror(new SwordPose(t, 0.35F + shudder, 0.12F, -0.75F + shudder, 0.85F, 10 * t, 38 * t), leftHanded);
                }
                case FIRE -> firing(1, shudder);
                case FADE -> firing(1 - JutsuShapes.ease((time - 5) / 8), 0);
            };
        }
        float raising = raising(player, partialTick);
        if (raising >= 0) { // isang daliri sa langit, relaks ang kabilang kamay
            float t = JutsuShapes.ease(raising / 8);
            float shudder = Mth.sin((player.tickCount + partialTick) * 2.5F) * 0.015F;
            return mirror(new SwordPose(t, -3.05F + shudder, -0.08F, 0.12F, -0.12F, -5 * t, 0), player.getMainArm() == HumanoidArm.LEFT);
        }
        float hurled = hurled(player, partialTick);
        if (hurled >= 0) { // ituturo pababa ang tatamaan
            float down = JutsuShapes.ease(hurled / 4);
            float fade = 1 - JutsuShapes.ease((hurled - 8) / 4);
            return mirror(new SwordPose(fade, Mth.lerp(down, -3.05F, -1.3F), -0.08F, 0.12F, -0.12F, Mth.lerp(down, -5, 12) * fade, 0),
                    player.getMainArm() == HumanoidArm.LEFT);
        }
        if (gathering(player)) {
            float t = JutsuShapes.ease((player.getTicksUsingItem() + partialTick) / 8);
            float shudder = Mth.sin((player.tickCount + partialTick) * 2.5F) * 0.02F;
            return new SwordPose(t, -2.95F + shudder, -0.3F, -2.95F - shudder, 0.3F, -7 * t, 0);
        }
        float thrown = thrown(player, partialTick);
        if (thrown >= 0) {
            float down = JutsuShapes.ease(thrown / 4);
            float fade = 1 - JutsuShapes.ease((thrown - 8) / 4);
            float arm = Mth.lerp(down, -2.95F, -1.15F);
            return new SwordPose(fade, arm, 0, arm, 0, Mth.lerp(down, -7, 20) * fade, 0);
        }
        return SwordPose.NONE;
    }

    private static SwordPose firing(float amount, float shudder) {
        return new SwordPose(amount, -1.5F + shudder, -0.12F, -1.5F - shudder, 0.12F, 12 * amount, 0);
    }

    private static SwordPose mirror(SwordPose pose, boolean mirrored) {
        return !mirrored ? pose : new SwordPose(pose.amount(), pose.leftX(), -pose.leftZ(), pose.rightX(), -pose.rightZ(), pose.lean(), -pose.spin());
    }

    /** Kamay na may ginagawang ki; null kapag wala. */
    public static InteractionHand castingHand(Player player, float partialTick) {
        if (wave(player) == null && lance(player, partialTick) == null && repulsion(player, partialTick) == null && tombTime(player, partialTick) < 0 && !gathering(player) && thrown(player, partialTick) < 0
                && raising(player, partialTick) < 0 && hurled(player, partialTick) < 0) {
            return null;
        }
        return isKi(player.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : isKi(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
    }

    public static View view(Player player, float partialTick) {
        TurtleWaveEntity wave = wave(player);
        float clock = player.tickCount + partialTick;
        double shudder = Math.sin(clock * 3) * 0.008;
        Vec3 rest = Vec3.ZERO;
        Vec3 restOther = new Vec3(0, -0.6, 0); // nasa ibaba ng screen
        DivineRepulsionEntity repulsion = repulsion(player, partialTick);
        if (repulsion != null) {
            float time = repulsion.pushTime(partialTick);
            Vec3 palms = new Vec3(-0.22, 0.12 + shudder, -0.15);
            Vec3 spread = new Vec3(0.12, 0.3, -0.35);
            if (time < 0) {
                float t = JutsuShapes.ease(repulsion.gather(partialTick) * 2);
                return new View(rest.lerp(palms, t), restOther.lerp(palms, t), 0, clock);
            }
            float open = JutsuShapes.ease(time / 2.5F);
            float back = JutsuShapes.ease((time - 12) / 8);
            return new View(palms.lerp(spread, open).lerp(rest, back), palms.lerp(spread, open).lerp(restOther, back), 0, clock);
        }
        float tomb = tombTime(player, partialTick);
        if (tomb >= 0) {
            Vec3 palms = new Vec3(-0.14, 0.05 + shudder, -0.15);
            Vec3 lifted = new Vec3(0.02, 0.5 + shudder, -0.25);
            float in = JutsuShapes.ease(tomb / 4);
            float up = JutsuShapes.ease((tomb - 7) / 4);
            float back = JutsuShapes.ease((tomb - 36) / 8);
            return new View(rest.lerp(palms, in).lerp(lifted, up).lerp(rest, back), restOther.lerp(palms, in).lerp(lifted, up).lerp(restOther, back), 0, clock);
        }
        DuskLanceEntity lance = lance(player, partialTick);
        if (lance != null) {
            float time = lance.phaseTime(partialTick);
            Vec3 spread = new Vec3(0.1, 0.12 + shudder, -0.1);
            Vec3 clasped = new Vec3(-0.24, 0.08 + shudder, -0.15);
            if (!lance.released()) {
                float t = JutsuShapes.ease(time / 6);
                Vec3 hands = spread.lerp(clasped, clasp(lance, partialTick));
                return new View(rest.lerp(hands, t), restOther.lerp(hands, t), 0, clock);
            }
            float thrust = JutsuShapes.ease(time / 2);
            float back = JutsuShapes.ease((time - 9) / 7);
            return new View(clasped.lerp(new Vec3(-0.2, 0.12, -0.5), thrust).lerp(rest, back), clasped.lerp(restOther, thrust), 0, clock);
        }
        if (wave != null) {
            float time = wave.phaseTime(partialTick);
            Vec3 cup = new Vec3(0.02, 0.02 + shudder, 0.05);
            Vec3 cupOther = new Vec3(-0.78, 0.06 + shudder, -0.2);
            Vec3 push = new Vec3(-0.3, 0.14 + shudder, -0.4);
            return switch (wave.phase()) {
                case CHARGE -> {
                    float t = JutsuShapes.ease(time / 6);
                    yield new View(rest.lerp(cup, t), restOther.lerp(cupOther, t), Math.min(1, time / TurtleWaveEntity.FULL_CHARGE), clock);
                }
                case FIRE -> {
                    float t = JutsuShapes.ease(time / 2);
                    yield new View(cup.lerp(push, t), cupOther.lerp(push, t), 0, clock);
                }
                case FADE -> {
                    float t = JutsuShapes.ease((time - 5) / 8);
                    yield new View(push.lerp(rest, t), push.lerp(restOther, t), 0, clock);
                }
            };
        }
        Vec3 pointing = new Vec3(-0.05, 0.55 + shudder, -0.25);
        float raising = raising(player, partialTick);
        if (raising >= 0) {
            return new View(rest.lerp(pointing, JutsuShapes.ease(raising / 8)), restOther, 0, clock);
        }
        float hurled = hurled(player, partialTick);
        if (hurled >= 0) {
            Vec3 aim = new Vec3(-0.2, 0.08, -0.5);
            return new View(pointing.lerp(aim, JutsuShapes.ease(hurled / 4)).lerp(rest, JutsuShapes.ease((hurled - 8) / 4)), restOther, 0, clock);
        }
        Vec3 raised = new Vec3(0.02, 0.5 + shudder, -0.25);
        if (gathering(player)) {
            float t = JutsuShapes.ease((player.getTicksUsingItem() + partialTick) / 8);
            return new View(rest.lerp(raised, t), restOther.lerp(raised, t), 0, clock);
        }
        float thrown = Math.max(0, thrown(player, partialTick));
        Vec3 push = new Vec3(-0.25, 0.05, -0.45);
        float down = JutsuShapes.ease(thrown / 4);
        float back = JutsuShapes.ease((thrown - 8) / 4);
        return new View(raised.lerp(push, down).lerp(rest, back), raised.lerp(push, down).lerp(restOther, back), 0, clock);
    }

    /** Bola sa first person; nasa pinagmulan ng view space ang camera. */
    public static void submitBall(SubmitNodeCollector out, PoseStack poseStack, Vec3 at, float grow, float time) {
        if (grow > 0.02F) {
            float radius = 0.05F + 0.13F * grow;
            out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                KiShapes.rays(pose, buffer, at, 0.9F * grow, time, grow);
                KiShapes.ball(pose, buffer, at, Vec3.ZERO, radius, time, 1);
            });
        }
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.levelState().cameraRenderState.pos;
        PoseStack poseStack = context.poseStack();
        for (Player player : client.level.players()) {
            float raising = raising(player, partialTick);
            if (raising >= 0) {
                float progress = Math.min(1, raising / SupernovaItem.CHARGE_TICKS);
                Vec3 feet = player.getPosition(partialTick);
                Vec3 sun = SupernovaEntity.center(player, feet, player.getViewYRot(partialTick), progress);
                poseStack.pushPose();
                poseStack.translate(-camera.x, -camera.y, -camera.z);
                context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                    SupernovaShapes.sun(pose, buffer, sun, camera, SupernovaEntity.radius(progress), raising);
                    SupernovaShapes.gather(pose, buffer, sun, SupernovaEntity.radius(progress), progress, raising);
                });
                poseStack.popPose();
                continue;
            }
            if (!gathering(player)) {
                continue;
            }
            float time = player.getTicksUsingItem() + partialTick;
            float progress = Math.min(1, time / SpiritBombItem.CHARGE_TICKS);
            Vec3 feet = player.getPosition(partialTick);
            Vec3 ball = SpiritBombEntity.center(player, feet, player.getViewYRot(partialTick), progress);
            float radius = SpiritBombEntity.radius(progress);
            poseStack.pushPose();
            poseStack.translate(-camera.x, -camera.y, -camera.z);
            context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                KiShapes.wisps(pose, buffer, feet, ball, radius, progress, time);
                KiShapes.ball(pose, buffer, ball, camera, radius, time, 1);
            });
            poseStack.popPose();
        }
    }
}
