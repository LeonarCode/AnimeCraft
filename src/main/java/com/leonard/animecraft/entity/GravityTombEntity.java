package com.leonard.animecraft.entity;

import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gravity Tomb: itim na bola ang lumilipad sa langit (ORB), hinihigop nito ang target at ang mismong lupa (PULL),
 * at mula sa mga tipak na iyon nabubuo ang buwan na nagkukulong sa kanila, hanggang magsara ito (SEAL).
 * Nasa gitna ng magiging buwan ang puwesto ng entity. Hinahati sa maraming tick ang mga block para hindi mag-freeze.
 */
public class GravityTombEntity extends TechniqueEntity {
    public static final int RADIUS = 10;
    public static final int HEIGHT = 22; // mula sa lupa hanggang gitna ng buwan
    public static final int ORB_TICKS = 20;
    public static final int LIFT_TICKS = 34;
    public static final int GROW_START = 48;
    public static final int SEAL_TICKS = 100;
    public static final int END_TICKS = 124;
    private static final int GROUND_SEARCH = 12;
    private static final int CARVE_TICKS = 66;
    private static final int CHUNKS = 170;
    private static final int CHUNK_FLIGHT = 26;
    private static final float CRUSH_DAMAGE = 30;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private static final EntityDataAccessor<Integer> DROP = SynchedEntityData.defineId(GravityTombEntity.class, EntityDataSerializers.INT);

    /** Tipak ng lupa na lumilipad papunta sa buwan; client lang. */
    public record Chunk(Vec3 start, BlockState state, float departs, float turn, float size) {
        /** 0 = nasa lupa pa, 1 = dumikit na. */
        public float progress(float time) {
            return (time - departs) / CHUNK_FLIGHT;
        }
    }

    private final Map<LivingEntity, Vec3> victims = new HashMap<>();
    private final Deque<BlockPos> crater = new ArrayDeque<>();
    private final Deque<BlockPos> moon = new ArrayDeque<>();
    private final List<BlockState> soil = new ArrayList<>();
    private final List<Chunk> chunks = new ArrayList<>();
    private LivingEntity target;
    private int craterPerTick;

    public GravityTombEntity(EntityType<? extends GravityTombEntity> type, Level level) {
        super(type, level);
    }

    public GravityTombEntity(ServerPlayer caster, LivingEntity target) {
        this(ModEntityTypes.GRAVITY_TOMB, caster.level());
        setCaster(caster);
        this.target = target;
        BlockPos ground = ground(caster.level(), target.blockPosition());
        int core = Math.min(ground.getY() + HEIGHT, caster.level().getMaxY() - RADIUS);
        entityData.set(DROP, core - ground.getY());
        setPos(ground.getX() + 0.5, core + 0.5, ground.getZ() + 0.5);
        caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, END_TICKS + 40, 0, false, false)); // baka mahukay ang tinatapakan
        level().playSound(null, caster.getX(), caster.getEyeY(), caster.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.5F, 0.5F);
    }

    /** Unang matibay na lupa sa ilalim, kahit lumilipad ang target. */
    private static BlockPos ground(ServerLevel level, BlockPos feet) {
        for (int down = 1; down <= GROUND_SEARCH; down++) {
            BlockPos pos = feet.below(down);
            if (level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
                return pos;
            }
        }
        return feet.below();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DROP, HEIGHT);
    }

    public Vec3 groundCenter() {
        return position().subtract(0, entityData.get(DROP), 0);
    }

    /** Laki ng buwan; mas mabilis lumaki sa dulo gaya ng nahihigop na lupa. */
    public static float moonRadius(float time) {
        float t = Mth.clamp((time - GROW_START) / (SEAL_TICKS - GROW_START), 0, 1);
        return RADIUS * (float) Math.pow(t, 0.7);
    }

    public List<Chunk> chunks() {
        return chunks;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (time == ORB_TICKS - 3) {
                sampleChunks();
            }
            if (time > ORB_TICKS && time < SEAL_TICKS) {
                dust();
            }
            return;
        }
        if (time < ORB_TICKS) {
            if (!(caster() instanceof ServerPlayer caster) || !caster.isAlive()) {
                discard();
            }
            return;
        }
        if (time == ORB_TICKS) {
            begin(level);
        }
        if (time < SEAL_TICKS) {
            pull();
            for (int i = 0; i < craterPerTick && !crater.isEmpty(); i++) {
                rip(level, crater.poll());
            }
            grow(level, moonRadius(time));
            rumble();
        } else if (time == SEAL_TICKS) {
            grow(level, RADIUS + 1);
            seal(level);
        } else if (time >= END_TICKS) {
            discard();
        }
    }

    private void begin(ServerLevel level) {
        Vec3 ground = groundCenter();
        if (target != null && target.isAlive() && target.level() == level) {
            victims.put(target, target.position());
        }
        if (caster() instanceof ServerPlayer caster) {
            for (LivingEntity victim : SwordServer.targets(caster, new AABB(ground, ground).inflate(RADIUS),
                    victim -> victim.position().distanceTo(ground) <= RADIUS)) {
                victims.put(victim, victim.position());
            }
        }
        BlockPos center = BlockPos.containing(ground);
        List<BlockPos> ripped = ball(center);
        Map<BlockPos, Double> order = new HashMap<>();
        ripped.forEach(pos -> order.put(pos, Math.sqrt(pos.distSqr(center)) + random.nextDouble() * 4)); // hindi pantay ang pagbitak
        ripped.sort(Comparator.comparingDouble(order::get));
        crater.addAll(ripped);
        craterPerTick = Mth.positiveCeilDiv(ripped.size(), CARVE_TICKS);
        List<BlockPos> ball = ball(blockPosition());
        ball.sort(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition())));
        moon.addAll(ball);
        sound(SoundEvents.WARDEN_SONIC_CHARGE, 6, 0.5F);
        sound(SoundEvents.END_PORTAL_SPAWN, 1.5F, 0.5F);
    }

    private static List<BlockPos> ball(BlockPos center) {
        List<BlockPos> ball = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS), center.offset(RADIUS, RADIUS, RADIUS))) {
            if (pos.distSqr(center) <= RADIUS * RADIUS) {
                ball.add(pos.immutable());
            }
        }
        return ball;
    }

    /** Hindi ginagalaw ang bedrock at mga lalagyan gaya ng chest. */
    private void rip(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity()
                || state.getDestroySpeed(level, pos) < 0 && !(state.getBlock() instanceof LiquidBlock)) {
            return;
        }
        if (state.canOcclude() && !(state.getBlock() instanceof FallingBlock)) {
            soil.add(state);
        }
        boolean rim = pos.distToCenterSqr(groundCenter()) > (RADIUS - 1.5) * (RADIUS - 1.5);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), rim ? Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS : QUIET); // dadaloy ang tubig sa gilid
    }

    /** Ang mismong nahukay na lupa ang bumubuo sa buwan. */
    private void grow(ServerLevel level, float radius) {
        while (radius > 0 && !moon.isEmpty() && moon.peek().distSqr(blockPosition()) <= radius * radius) {
            BlockPos pos = moon.poll();
            if (level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, soil.isEmpty() ? Blocks.STONE.defaultBlockState() : soil.get(random.nextInt(soil.size())), QUIET);
            }
        }
    }

    /** Paikot na iniaangat ang mga nahuli papunta sa gitna, saka hinahawakan doon. */
    private void pull() {
        float t = Mth.clamp((float) (time - ORB_TICKS) / LIFT_TICKS, 0, 1);
        double along = t * t * (3 - 2 * t);
        victims.forEach((victim, start) -> {
            if (!victim.isAlive() || victim.level() != level()) {
                return;
            }
            Vec3 core = position().subtract(0, victim.getBbHeight() / 2, 0);
            double angle = t * 7 + victim.getId();
            double swirl = Math.sin(t * Math.PI) * 2;
            Vec3 at = start.lerp(core, along).add(Math.cos(angle) * swirl, 0, Math.sin(angle) * swirl);
            victim.stopRiding();
            if (victim instanceof ServerPlayer player) {
                player.teleportTo(at.x, at.y, at.z);
            } else {
                victim.setPos(at);
            }
            victim.setDeltaMovement(Vec3.ZERO);
            victim.resetFallDistance();
            victim.needsSync = true;
        });
    }

    private void rumble() {
        if (time % 5 == 0) {
            Vec3 ground = groundCenter();
            level().playSound(null, ground.x, ground.y, ground.z, SoundEvents.DEEPSLATE_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 4, 0.5F);
        }
        if (time % 20 == 0) {
            sound(SoundEvents.MACE_SMASH_GROUND, 4, 0.5F);
        }
    }

    private void seal(ServerLevel level) {
        var source = caster() instanceof ServerPlayer caster ? level.damageSources().playerAttack(caster) : level.damageSources().inWall();
        victims.keySet().forEach(victim -> {
            if (victim.isAlive() && victim.level() == level) {
                ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
                victim.hurtServer(level, source, CRUSH_DAMAGE);
            }
        });
        victims.clear();
        sound(SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5F);
        sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 6, 0.5F);
        sound(SoundEvents.BELL_RESONATE, 4, 0.5F);
    }

    // --- Client ---

    private void sampleChunks() {
        Vec3 ground = groundCenter();
        for (int i = 0; i < CHUNKS; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double flat = Math.sqrt(random.nextDouble()) * RADIUS * 0.95;
            BlockPos pos = BlockPos.containing(ground.x + Math.cos(angle) * flat, ground.y + 5, ground.z + Math.sin(angle) * flat);
            for (int down = 0; down < 9 && level().getBlockState(pos).isAir(); down++) {
                pos = pos.below();
            }
            if (random.nextInt(3) == 0) {
                pos = pos.below(1 + random.nextInt(4)); // may galing din sa ilalim
            }
            BlockState state = level().getBlockState(pos);
            if (state.isAir() || !state.canOcclude() || state.hasBlockEntity()) {
                continue;
            }
            float departs = ORB_TICKS + (float) flat * 1.5F + random.nextFloat() * (SEAL_TICKS - ORB_TICKS - CHUNK_FLIGHT - RADIUS * 1.5F);
            chunks.add(new Chunk(Vec3.atCenterOf(pos), state, departs, random.nextFloat() * 6.28F, 0.7F + random.nextFloat() * 1.3F));
        }
    }

    private void dust() {
        Vec3 ground = groundCenter();
        for (int i = 0; i < 14; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double flat = Math.sqrt(random.nextDouble()) * RADIUS;
            BlockPos pos = BlockPos.containing(ground.x + Math.cos(angle) * flat, ground.y + 1, ground.z + Math.sin(angle) * flat);
            for (int down = 0; down < RADIUS && level().getBlockState(pos).isAir(); down++) {
                pos = pos.below();
            }
            BlockState state = level().getBlockState(pos);
            if (!state.isAir()) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.8, 0);
                if (i % 4 == 0) {
                    level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.12, 0);
                }
            }
        }
    }
}
