package com.leonard.animecraft.sword;

import com.leonard.animecraft.item.MoonGodDreamEffects;
import com.leonard.animecraft.sword.SwordFxPayload.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Isang tumatakbong move: pag-iipon, saka ang mismong atake. Iisang bilis at tagal ang ginagamit dito at sa
 * client/sword, kaya sabay ang nakikita at ang tama kahit walang hiwalay na entity.
 */
public abstract class SwordMove {
    public static final double GETSUGA_SPEED = 1.7;
    public static final double WAVE_SPEED = 1.3;
    public static final double TIGER_SPEED = 1.1;
    public static final double DASH_SPEED = 1.7;
    public static final int DASH_TICKS = 6;
    public static final int BURST_TICK = 14; // mula sa simula ng dash
    public static final double DRAGON_SPEED = 0.7;
    public static final int DRAGON_TICKS = 25;
    public static final int THROW_MAX_TICKS = 80;
    private static final double THROW_SPEED = 2.4;
    private static final double THROW_GRAVITY = 0.06;

    private static final double GETSUGA_RANGE = 30;
    private static final double WAVE_RANGE = 9;
    private static final double TIGER_RANGE = 18;

    final ServerPlayer player;
    final ItemStack stack;
    final SwordStyle style;
    private final ServerLevel level;
    private final int windup;
    private int time;
    Vec3 look = Vec3.ZERO;

    private SwordMove(ServerPlayer player, ItemStack stack, SwordStyle style, int windup) {
        this.player = player;
        this.stack = stack;
        this.style = style;
        this.level = player.level();
        this.windup = windup;
    }

    static SwordMove signature(ServerPlayer player, ItemStack stack, SwordStyle style) {
        return switch (style) {
            case GETSUGA -> new Flying(player, stack, style, style.windup, GETSUGA_SPEED, GETSUGA_RANGE, 2.6, 2.0F);
            case FLAME -> new Flying(player, stack, style, style.windup, TIGER_SPEED, TIGER_RANGE, 1.5, 1.5F);
            case WATER -> new Dragon(player, stack);
            case LIGHTNING -> new Thrust(player, stack);
            case HAGOROMO -> new Throw(player, stack);
            case FLASH -> throw new IllegalArgumentException("Walang signature move ang " + style);
        };
    }

    /** Maliit na Getsuga sa dulo ng combo: walang pag-iipon. */
    static SwordMove wave(ServerPlayer player, ItemStack stack) {
        return new Flying(player, stack, SwordStyle.GETSUGA, 0, WAVE_SPEED, WAVE_RANGE, 1.3, 0.75F);
    }

    /** Hindi makakahiwa o makakapag-move ulit habang totoo ito. */
    boolean busy() {
        return windup > 0 && time <= windup;
    }

    final boolean tick() {
        if (!player.isAlive() || player.isRemoved() || player.isSpectator() || player.level() != level) {
            return false;
        }
        if (time < windup && MoonGodDreamEffects.isBound(player)) {
            return false;
        }
        int since = time++ - windup;
        if (since < 0) {
            return true;
        }
        if (since == 0) {
            look = player.getLookAngle();
            launch();
        }
        return attack(since);
    }

    int time() {
        return time;
    }

    abstract void launch();

    /** @param since ticks mula nang bitawan; false kapag tapos na */
    abstract boolean attack(int since);

    /** Lumilipad na atake: Getsuga, maliit na wave, at Flame Tiger. Tumatagos sa mobs, humihinto sa pader. */
    private static final class Flying extends SwordMove {
        private final double speed;
        private final double range;
        private final double radius;
        private final float power;
        private final boolean small;
        private final Set<LivingEntity> hit = new LinkedHashSet<>();
        private Vec3 origin;
        private double length;

        private Flying(ServerPlayer player, ItemStack stack, SwordStyle style, int windup,
                       double speed, double range, double radius, float power) {
            super(player, stack, style, windup);
            this.speed = speed;
            this.range = range;
            this.radius = radius;
            this.power = power;
            this.small = windup == 0;
        }

        @Override
        void launch() {
            origin = player.getEyePosition().subtract(0, 0.3, 0);
            length = SwordServer.clip(player, origin, origin.add(look.scale(range))).getLocation().distanceTo(origin);
            SwordServer.fx(player, style, small ? Kind.WAVE : Kind.LAUNCH, origin,
                    player.getYRot(), player.getXRot(), (float) length);
            if (style == SwordStyle.FLAME) {
                SwordServer.play(player, SoundEvents.RAVAGER_ROAR, 1.2F, 1.2F);
                SwordServer.play(player, SoundEvents.BLAZE_SHOOT, 1.0F, 0.6F);
            } else if (!small) {
                SwordServer.play(player, SoundEvents.WARDEN_SONIC_BOOM, 0.9F, 1.3F);
                SwordServer.play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.5F);
            }
        }

        @Override
        boolean attack(int since) {
            Vec3 from = origin.add(look.scale(Math.min(length, since * speed)));
            Vec3 to = origin.add(look.scale(Math.min(length, (since + 1) * speed)));
            for (LivingEntity victim : SwordServer.targets(player, new AABB(from, to).inflate(radius + 1),
                    victim -> !hit.contains(victim) && touches(victim, from, to, radius)
                            && SwordServer.open(player, from, SwordServer.center(victim)))) {
                hit.add(victim);
                strike(victim, power);
            }
            if ((since + 1) * speed < length) {
                return true;
            }
            if (style == SwordStyle.FLAME) {
                explode(to);
            } else if (length < range - 0.1) {
                SwordServer.impact(player, style, to);
            }
            return false;
        }

        private void strike(LivingEntity victim, float multiplier) {
            if (SwordServer.hurtFully(player, stack, victim, multiplier)) {
                SwordServer.push(victim, look, small ? 0.4 : 0.9);
                if (style == SwordStyle.FLAME) {
                    victim.igniteForSeconds(6);
                }
            }
        }

        /** Kagat ng tigre sa dulo. Walang sinisirang block at walang iniiwang apoy sa lupa. */
        private void explode(Vec3 end) {
            Vec3 pos = end.subtract(look.scale(0.4)); // para hindi nasa loob ng pader
            SwordServer.impact(player, style, pos);
            SwordServer.playAt(player, pos, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.1F);
            for (LivingEntity victim : SwordServer.targets(player, new AABB(pos, pos).inflate(3.5),
                    victim -> SwordServer.open(player, pos, SwordServer.center(victim)))) {
                strike(victim, 1.0F);
            }
        }
    }

    /** Constant Flux: sumusugod habang umiikot ang water dragon; bawat ikot ay mas malakas ang tama. */
    private static final class Dragon extends SwordMove {
        private static final int HIT_EVERY = 5;
        private static final double RADIUS = 3.2;

        private Dragon(ServerPlayer player, ItemStack stack) {
            super(player, stack, SwordStyle.WATER, SwordStyle.WATER.windup);
        }

        @Override
        boolean busy() {
            return time() <= style.windup + DRAGON_TICKS;
        }

        @Override
        void launch() {
            SwordServer.fx(player, style, Kind.LAUNCH, player.position(), player.getYRot(), player.getXRot(), 0);
            SwordServer.play(player, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.0F, 0.9F);
            SwordServer.play(player, SoundEvents.ENDER_DRAGON_GROWL, 0.35F, 1.7F);
        }

        @Override
        boolean attack(int since) {
            player.resetFallDistance();
            if (since % HIT_EVERY == 0) {
                float power = 0.35F + 0.1F * (since / HIT_EVERY);
                Vec3 middle = SwordServer.center(player).add(look.scale(1.2));
                for (LivingEntity victim : SwordServer.targets(player, new AABB(middle, middle).inflate(RADIUS + 1),
                        victim -> touches(victim, middle, middle, RADIUS) && player.hasLineOfSight(victim))) {
                    if (SwordServer.hurtFully(player, stack, victim, power)) {
                        victim.clearFire();
                        SwordServer.push(victim, look, 0.25); // natatangay ng agos
                    }
                }
                SwordServer.play(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.6F, 1.0F + since * 0.02F);
            }
            return since < DRAGON_TICKS - 1;
        }
    }

    /** Saksak na may Chidori: tumatagos sa mga nadaanan, saka sabay-sabay na sumasabog ang kidlat sa kanila. */
    private static final class Thrust extends SwordMove {
        private static final double RADIUS = 1.3;
        private static final double BLADE_REACH = 1.8;
        private final Set<LivingEntity> pierced = new LinkedHashSet<>();
        private Vec3 last = Vec3.ZERO;

        private Thrust(ServerPlayer player, ItemStack stack) {
            super(player, stack, SwordStyle.LIGHTNING, SwordStyle.LIGHTNING.windup);
        }

        @Override
        boolean busy() {
            return time() <= style.windup + DASH_TICKS;
        }

        @Override
        void launch() {
            last = SwordServer.center(player);
            SwordServer.fx(player, style, Kind.LAUNCH, player.position(), player.getYRot(), player.getXRot(), 0);
            SwordServer.play(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.6F);
            SwordServer.play(player, SoundEvents.TRIDENT_RIPTIDE_2.value(), 0.7F, 1.5F);
        }

        @Override
        boolean attack(int since) {
            if (since <= DASH_TICKS + 1) {
                player.resetFallDistance();
                pierce();
            }
            if (since < BURST_TICK) {
                return true;
            }
            for (LivingEntity victim : pierced) {
                if (victim.isAlive() && victim.level() == player.level()) {
                    SwordServer.hurtFully(player, stack, victim, 0.9F);
                    SwordServer.impact(player, style, SwordServer.center(victim));
                }
            }
            if (!pierced.isEmpty()) {
                SwordServer.playAt(player, SwordServer.center(pierced.iterator().next()),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F, 1.8F);
            }
            return false;
        }

        private void pierce() {
            Vec3 from = last;
            last = SwordServer.center(player);
            Vec3 tip = last.add(look.scale(BLADE_REACH));
            for (LivingEntity victim : SwordServer.targets(player, new AABB(from, tip).inflate(RADIUS + 1),
                    victim -> !pierced.contains(victim) && touches(victim, from, tip, RADIUS)
                            && player.hasLineOfSight(victim))) {
                pierced.add(victim);
                SwordServer.hurtFully(player, stack, victim, 1.0F);
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 5), player); // paralisado
            }
        }
    }

    /** Arko ng inihagis na espada; ito rin ang gamit ng client sa pagguhit. */
    public static Vec3 thrownAt(Vec3 origin, Vec3 look, double time) {
        return origin.add(look.scale(THROW_SPEED * time)).subtract(0, THROW_GRAVITY * time * time / 2, 0);
    }

    /** Hagis na parang trident: hihinto sa unang mob o block, at doon lilipat ang player kasabay ng purple na kidlat. */
    private static final class Throw extends SwordMove {
        private static final double BLADE_RADIUS = 0.35;
        private static final double BURST_RADIUS = 3.0;
        private Vec3 origin = Vec3.ZERO;

        private Throw(ServerPlayer player, ItemStack stack) {
            super(player, stack, SwordStyle.HAGOROMO, SwordStyle.HAGOROMO.windup);
        }

        /** Nasa ere pa ang espada, kaya walang maihihiwa o maihahagis. */
        @Override
        boolean busy() {
            return true;
        }

        @Override
        void launch() {
            origin = player.getEyePosition();
            SwordServer.fx(player, style, Kind.LAUNCH, origin, player.getYRot(), player.getXRot(), 0);
            SwordServer.play(player, SoundEvents.TRIDENT_THROW.value(), 1.0F, 0.9F);
        }

        @Override
        boolean attack(int since) {
            Vec3 from = thrownAt(origin, look, since);
            Vec3 to = thrownAt(origin, look, since + 1);
            // Walang nabagsakan (void o malayong chunk): babalik lang ang espada sa kamay.
            if (since >= THROW_MAX_TICKS || !player.level().isLoaded(BlockPos.containing(to))) {
                SwordServer.impact(player, style, from);
                return false;
            }
            BlockHitResult block = SwordServer.clip(player, from, to);
            Vec3 end = block.getLocation();
            LivingEntity victim = SwordServer.targets(player, new AABB(from, end).inflate(BLADE_RADIUS + 1),
                            entity -> touches(entity, from, end, BLADE_RADIUS)).stream()
                    .min(Comparator.comparingDouble(entity -> SwordServer.center(entity).distanceToSqr(from))).orElse(null);
            if (victim != null) {
                SwordServer.hurtFully(player, stack, victim, 1.5F);
                Vec3 back = new Vec3(look.x, 0, look.z).normalize().scale(victim.getBbWidth() / 2 + 0.8);
                land(SwordServer.center(victim), new Vec3(victim.getX(), victim.getY(), victim.getZ()).subtract(back), victim);
                return false;
            }
            if (block.getType() == HitResult.Type.MISS) {
                return true;
            }
            Vec3 face = block.getDirection().getUnitVec3();
            double height = player.getBbHeight();
            double feet = face.y > 0 ? 0.01 : face.y < 0 ? -height - 0.01 : -height / 2;
            land(end, end.add(face.x * 0.35, feet, face.z * 0.35), null);
            return false;
        }

        private void land(Vec3 blade, Vec3 wanted, LivingEntity struck) {
            Vec3 spot = MoonGodDreamEffects.isBound(player) ? null : freeSpot(wanted);
            if (spot != null) {
                SwordServer.impact(player, style, SwordServer.center(player));
                SwordServer.play(player, SoundEvents.PLAYER_TELEPORT, 0.8F, 1.3F);
                player.stopRiding();
                player.teleportTo(spot.x, spot.y, spot.z);
                player.setDeltaMovement(Vec3.ZERO);
                player.resetFallDistance();
                SwordServer.play(player, SoundEvents.PLAYER_TELEPORT, 0.8F, 1.6F);
            }
            SwordServer.impact(player, style, blade);
            SwordServer.playAt(player, blade, SoundEvents.TRIDENT_HIT_GROUND, 1.0F, 1.0F);
            SwordServer.playAt(player, blade, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7F, 1.6F);
            Vec3 middle = blade.subtract(look.scale(0.3)); // para hindi nasa loob ng block
            List<LivingEntity> victims = SwordServer.targets(player, new AABB(middle, middle).inflate(BURST_RADIUS),
                    entity -> entity == struck || SwordServer.open(player, middle, SwordServer.center(entity)));
            // Kapareho ng kulog ng Kusanagi; hiwalay ang struck dahil baka napatay na ito ng hagis.
            if (struck != null || !victims.isEmpty()) {
                SwordServer.playAt(player, blade, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F, 1.8F);
            }
            for (LivingEntity victim : victims) {
                if (victim != struck) {
                    SwordServer.hurtFully(player, stack, victim, 0.8F);
                }
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 3), player);
            }
        }

        /** Pinakamalapit na puwestong kasya ang player; null kung wala, para hindi maipit sa block. */
        private Vec3 freeSpot(Vec3 wanted) {
            for (double back = 0; back <= 2; back += 0.5) {
                for (double rise : new double[]{0, 0.5, 1, -0.5, -1, 1.5}) {
                    Vec3 spot = wanted.subtract(look.scale(back)).add(0, rise, 0);
                    AABB body = player.getBoundingBox().move(spot.subtract(player.position()));
                    if (player.level().getWorldBorder().isWithinBounds(body) && player.level().noCollision(player, body)) {
                        return spot;
                    }
                }
            }
            return null;
        }
    }

    private static boolean touches(LivingEntity victim, Vec3 from, Vec3 to, double radius) {
        AABB box = victim.getBoundingBox().inflate(radius);
        return box.contains(from) || box.contains(to) || box.clip(from, to).isPresent();
    }
}
