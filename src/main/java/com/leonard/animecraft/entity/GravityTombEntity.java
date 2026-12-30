package com.leonard.animecraft.entity;

import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
 * Kapag ang Ascended Pale Empress ang target (isGrand), doble ang laki, iginuguhit lang ang buwan, at aakyat ito
 * hanggang maging pangalawang buwan sa langit (SecondMoon).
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
    public static final int GRAND_RADIUS = 20;
    public static final int GRAND_HEIGHT = 44;
    public static final int RISE_TICKS = 200;
    private static final double RISE = 340;
    private static final int GROUND_SEARCH = 12;
    private static final int CARVE_TICKS = 66;
    private static final int CHUNKS = 170;
    private static final int CHUNK_FLIGHT = 26;
    private static final float CRUSH_DAMAGE = 30;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private static final EntityDataAccessor<Integer> DROP = SynchedEntityData.defineId(GravityTombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GRAND = SynchedEntityData.defineId(GravityTombEntity.class, EntityDataSerializers.BOOLEAN);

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
        boolean grand = target instanceof PaleEmpressEntity empress && empress.isAscended();
        entityData.set(GRAND, grand);
        int core = grand ? ground.getY() + GRAND_HEIGHT : Math.min(ground.getY() + HEIGHT, caster.level().getMaxY() - RADIUS);
        entityData.set(DROP, core - ground.getY());
        setPos(ground.getX() + 0.5, core + 0.5, ground.getZ() + 0.5);
        caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, END_TICKS + (grand ? 240 : 40), 0, false, false)); // baka mahukay ang tinatapakan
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
        builder.define(GRAND, false);
    }

    public Vec3 groundCenter() {
        return position().subtract(0, entityData.get(DROP), 0);
    }

    public boolean isGrand() {
        return entityData.get(GRAND);
    }

    public int radius() {
        return isGrand() ? GRAND_RADIUS : RADIUS;
    }

    /** 0 = kasasara lang, 1 = nasa langit na. */
    public static float rise(float time) {
        return Mth.clamp((time - END_TICKS) / RISE_TICKS, 0, 1);
    }

    /** Taas ng paakyat na buwan mula sa pinagsarahan; mabagal sa simula. */
    public static double lift(float time) {
        return RISE * Math.pow(rise(time), 2.2);
    }

    /** Laki ng buwan; mas mabilis lumaki sa dulo gaya ng nahihigop na lupa. */
    public float moonRadius(float time) {
        float t = Mth.clamp((time - GROW_START) / (SEAL_TICKS - GROW_START), 0, 1);
        return radius() * (float) Math.pow(t, 0.7);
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
            } else if (isGrand() && time > END_TICKS) {
                shed();
            }
            return;
        }
        if (isGrand() && time < SEAL_TICKS && target instanceof PaleEmpressEntity empress) {
            empress.bind();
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
            grow(level, radius() + 1);
            seal(level);
        } else if (time >= END_TICKS + (isGrand() ? RISE_TICKS : 0)) {
            if (isGrand() && caster() instanceof ServerPlayer caster) {
                caster.sendOverlayMessage(Component.translatable("message.animecraft.second_moon"));
            }
            discard();
        } else if (isGrand() && time % 10 == 0) {
            double height = lift(time);
            level.playSound(null, getX(), getY() + Math.min(height, 40), getZ(), SoundEvents.DEEPSLATE_BREAK, net.minecraft.sounds.SoundSource.PLAYERS,
                    6 * (1 - rise(time)) + 0.5F, 0.5F);
        }
    }

    private void begin(ServerLevel level) {
        Vec3 ground = groundCenter();
        if (target != null && target.isAlive() && target.level() == level) {
            victims.put(target, target.position());
        }
        if (caster() instanceof ServerPlayer caster) {
            for (LivingEntity victim : SwordServer.targets(caster, new AABB(ground, ground).inflate(radius()),
                    victim -> victim.position().distanceTo(ground) <= radius())) {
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
        if (!isGrand()) {
            List<BlockPos> ball = ball(blockPosition());
            ball.sort(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition())));
            moon.addAll(ball);
        }
        sound(SoundEvents.WARDEN_SONIC_CHARGE, 6, 0.5F);
        sound(SoundEvents.END_PORTAL_SPAWN, 1.5F, 0.5F);
    }

    private List<BlockPos> ball(BlockPos center) {
        int radius = radius();
        List<BlockPos> ball = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (pos.distSqr(center) <= radius * radius) {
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
        boolean rim = pos.distToCenterSqr(groundCenter()) > (radius() - 1.5) * (radius() - 1.5);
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
        boolean caught = isGrand() && target instanceof PaleEmpressEntity && target.isAlive() && target.level() == level;
        victims.forEach((victim, start) -> {
            if (victim.isAlive() && victim.level() == level && !(caught && victim == target)) {
                if (isGrand()) { // aakyat ang buwan, kaya siya lang ang maiiwan sa loob
                    victim.teleportTo(start.x, start.y, start.z);
                }
                ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
                victim.hurtServer(level, source, CRUSH_DAMAGE);
            }
        });
        victims.clear();
        if (caught) {
            boolean near = caster() instanceof ServerPlayer caster && caster.isAlive();
            ((PaleEmpressEntity) target).entomb(level, near ? caster().position() : groundCenter().add(radius() + 2, 1, 0), source);
            SecondMoon.raise(level.getServer(), END_TICKS - SEAL_TICKS + RISE_TICKS - 40);
        } else if (isGrand()) { // nawala siya bago magsara: walang aakyat
            discard();
        }
        sound(SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5F);
        sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 6, 0.5F);
        sound(SoundEvents.BELL_RESONATE, 4, 0.5F);
    }

    // --- Client ---

    private void sampleChunks() {
        Vec3 ground = groundCenter();
        for (int i = 0; i < CHUNKS * (isGrand() ? 2 : 1); i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double flat = Math.sqrt(random.nextDouble()) * radius() * 0.95;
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
            float departs = ORB_TICKS + (float) flat * 1.5F + random.nextFloat() * (SEAL_TICKS - ORB_TICKS - CHUNK_FLIGHT - radius() * 1.5F);
            chunks.add(new Chunk(Vec3.atCenterOf(pos), state, departs, random.nextFloat() * 6.28F, 0.7F + random.nextFloat() * 1.3F));
        }
    }

    /** Mga batong nalalaglag sa paakyat na buwan. */
    private void shed() {
        if (chunks.isEmpty() || rise(time) > 0.7F) {
            return;
        }
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double flat = Math.sqrt(random.nextDouble()) * GRAND_RADIUS * 0.8;
            double under = Math.sqrt(GRAND_RADIUS * GRAND_RADIUS - flat * flat);
            BlockState state = chunks.get(random.nextInt(chunks.size())).state();
            level().addAlwaysVisibleParticle(new BlockParticleOption(i % 3 == 0 ? ParticleTypes.FALLING_DUST : ParticleTypes.BLOCK, state), true,
                    getX() + Math.cos(angle) * flat, getY() + lift(time) - under, getZ() + Math.sin(angle) * flat, 0, -0.3, 0);
        }
    }

    private void dust() {
        Vec3 ground = groundCenter();
        for (int i = 0; i < 14; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double flat = Math.sqrt(random.nextDouble()) * radius();
            BlockPos pos = BlockPos.containing(ground.x + Math.cos(angle) * flat, ground.y + 1, ground.z + Math.sin(angle) * flat);
            for (int down = 0; down < radius() && level().getBlockState(pos).isAir(); down++) {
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
