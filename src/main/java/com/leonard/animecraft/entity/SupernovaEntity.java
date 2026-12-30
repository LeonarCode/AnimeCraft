package com.leonard.animecraft.entity;

import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ang araw ng Supernova: bumabagsak at tinutunaw ang nadadaanan (FALL), bumabaon (SINK),
 * lumiliit saglit (COLLAPSE), saka kumakalat ang apoy hanggang DESTROY_RADIUS (BURST).
 *
 * Mangkok ang hukay at hindi buong bola: milyon-milyong block ang bola na ganito kalapad.
 * Bawat haligi ng block, mula gitna palabas, kasabay ng apoy (front) na siya ring nananakit.
 */
public class SupernovaEntity extends ThrowableItemProjectile {
    public enum Phase {FALL, SINK, COLLAPSE, BURST}

    public static final float RADIUS = 8;
    /** Limang beses ng Spirit Bomb. */
    public static final int DESTROY_RADIUS = SpiritBombEntity.DESTROY_RADIUS * 5;
    public static final int CRATER_DEPTH = 30;
    public static final int COLLAPSE_TICKS = 12;
    /** Pinakamabilis na paglawak ng apoy; bumabagal kapag hindi kaya ng server. */
    public static final int BURST_TICKS = 100;
    public static final int LINGER_TICKS = 40;

    private static final double SPEED = 0.9;
    private static final double SINK_SPEED = 0.4;
    private static final int SINK_TICKS = 20;
    private static final int MAX_FALL_TICKS = 160;
    private static final int MAX_BURST_TICKS = 1200; // kapag ayaw mag-load ng isang chunk
    private static final double AIM_RANGE = 120;
    private static final float CENTER_DAMAGE = 150;
    private static final float EDGE_DAMAGE = 40;
    private static final double KNOCKBACK = 5;
    private static final long TICK_BUDGET = 25_000_000; // nanoseconds
    private static final int CRUST = 6; // kapal ng basalt na pumipigil sa tubig
    private static final int CLEAR = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
            | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(SupernovaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FRONT = SynchedEntityData.defineId(SupernovaEntity.class, EntityDataSerializers.FLOAT);

    private record Column(int x, int z, double distance) {
    }

    private Deque<Column> columns = new ArrayDeque<>();
    private final List<Column> unloaded = new ArrayList<>();
    private final Set<Integer> burned = new HashSet<>();
    private Phase lastPhase = Phase.FALL;
    private int time;
    private int finished = -1;
    private float oldFront;
    private float front;

    public SupernovaEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public SupernovaEntity(Level level, Player owner, ItemStack stack) {
        super(ModEntityTypes.SUPERNOVA, owner, level, stack);
        Vec3 start = center(owner, owner.position(), owner.getYRot(), 1);
        Vec3 eye = owner.getEyePosition();
        Vec3 aim = level.clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
        setPos(start.x, start.y, start.z);
        setDeltaMovement(aim.subtract(start).normalize().scale(SPEED));
    }

    /** Laki ng araw habang iniipon: matagal na maliit na apoy, saka biglang lalaki. */
    public static float radius(float progress) {
        float t = Mth.clamp(progress, 0, 1);
        return 0.3F + (RADIUS - 0.3F) * t * t * (3 - 2 * t);
    }

    public static Vec3 center(Player caster, Vec3 feet, float yaw, float progress) {
        return SpiritBombEntity.center(caster, feet, yaw, progress, radius(progress));
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SUPERNOVA;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 0);
        builder.define(FRONT, 0.0F);
    }

    /** Sa client, nagpapalit lang kasabay ng pag-reset ng time sa tick, para walang kumukurap na frame. */
    public Phase phase() {
        return level().isClientSide() ? lastPhase : syncedPhase();
    }

    private Phase syncedPhase() {
        return Phase.values()[entityData.get(PHASE)];
    }

    public float phaseTime(float partialTick) {
        return time + partialTick;
    }

    /** Layo na ng apoy mula sa gitna. */
    public float front(float partialTick) {
        return Mth.lerp(partialTick, oldFront, front);
    }

    /** 1 habang kumakalat, pababa sa 0 pagkatapos. */
    public float fade(float partialTick) {
        return finished < 0 ? 1 : Mth.clamp(1 - (time - finished + partialTick) / LINGER_TICKS, 0, 1);
    }

    @Override
    public void tick() {
        baseTick();
        if (syncedPhase() != lastPhase) {
            lastPhase = syncedPhase();
            time = 0;
        }
        time++;
        if (level() instanceof ServerLevel level) {
            if (time % 20 == 1) { // 2 segundo ang bisa; hindi titigil o mapuputol ang hukay kahit malayo ang caster
                level.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunkPosition(), DESTROY_RADIUS / 16 + 3);
            }
            switch (syncedPhase()) {
                case FALL -> fall(level);
                case SINK -> sink(level);
                case COLLAPSE -> collapse(level);
                case BURST -> burst(level);
            }
        }
        if (phase() == Phase.FALL || phase() == Phase.SINK) {
            Vec3 next = position().add(getDeltaMovement());
            setPos(next.x, next.y, next.z);
        }
        oldFront = front;
        front = entityData.get(FRONT);
        if (finished < 0 && phase() == Phase.BURST && front >= DESTROY_RADIUS) {
            finished = time;
        }
    }

    private void enter(Phase phase) {
        entityData.set(PHASE, phase.ordinal());
        needsSync = true;
    }

    private void fall(ServerLevel level) {
        Vec3 velocity = getDeltaMovement();
        // Lampas sa natutunaw na: kung hindi, wala na itong tatamaang lupa at babaon hanggang bedrock.
        Vec3 ahead = position().add(velocity.normalize().scale(RADIUS + 1.5));
        boolean ground = level.clip(new ClipContext(position(), ahead, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() != HitResult.Type.MISS;
        melt(level);
        victims(level, RADIUS).forEach(victim -> carry(victim, velocity));
        if (time % 8 == 1) {
            sound(level, SoundEvents.BLAZE_AMBIENT, 5, 0.5F);
            sound(level, SoundEvents.FIRE_AMBIENT, 6, 0.5F);
        }
        if (ground || time >= MAX_FALL_TICKS) {
            enter(Phase.SINK);
            setDeltaMovement(velocity.normalize().scale(SINK_SPEED));
            sound(level, SoundEvents.GENERIC_EXPLODE.value(), 5, 0.6F);
        }
    }

    private void sink(ServerLevel level) {
        melt(level);
        victims(level, RADIUS).forEach(victim -> carry(victim, getDeltaMovement()));
        if (time % 4 == 0) {
            sound(level, SoundEvents.LAVA_EXTINGUISH, 4, 0.5F);
            sound(level, SoundEvents.WARDEN_HEARTBEAT, 5, 0.6F + time * 0.05F);
        }
        if (time >= SINK_TICKS) {
            enter(Phase.COLLAPSE);
            setDeltaMovement(Vec3.ZERO);
            sound(level, SoundEvents.BEACON_DEACTIVATE, 8, 0.5F);
        }
    }

    /** Katahimikan bago ang sabog. */
    private void collapse(ServerLevel level) {
        if (time < COLLAPSE_TICKS) {
            return;
        }
        enter(Phase.BURST);
        int reach = DESTROY_RADIUS + 2;
        List<Column> all = new ArrayList<>();
        BlockPos center = blockPosition();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance <= reach) {
                    all.add(new Column(center.getX() + x, center.getZ() + z, distance));
                }
            }
        }
        all.sort(Comparator.comparingDouble(Column::distance));
        columns = new ArrayDeque<>(all);
        for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, area(DESTROY_RADIUS), this::isAlly)) {
            ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0, false, false));
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, getX(), getY(), getZ(), 8, 6, 3, 6, 0);
        sound(level, SoundEvents.GENERIC_EXPLODE.value(), 16, 0.5F);
        sound(level, SoundEvents.LIGHTNING_BOLT_THUNDER, 16, 0.5F);
        sound(level, SoundEvents.WARDEN_SONIC_BOOM, 12, 0.5F);
    }

    private void burst(ServerLevel level) {
        for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, area(DESTROY_RADIUS + 16), this::isAlly)) {
            ally.resetFallDistance(); // nawala ang lupa sa ilalim nila
        }
        if (finished >= 0) {
            if (time - finished >= LINGER_TICKS) {
                discard();
            }
            return;
        }
        double reach = Math.min(DESTROY_RADIUS + 2, (DESTROY_RADIUS + 2.0) * time / BURST_TICKS);
        long deadline = System.nanoTime() + TICK_BUDGET;
        while (!columns.isEmpty() && columns.peek().distance <= reach && System.nanoTime() < deadline) {
            Column column = columns.poll();
            if (level.getChunkSource().getChunkNow(column.x >> 4, column.z >> 4) == null) {
                unloaded.add(column);
            } else {
                carve(level, column);
            }
        }
        double reached = columns.isEmpty() ? DESTROY_RADIUS : Math.min(columns.peek().distance, DESTROY_RADIUS - 0.01);
        if (columns.isEmpty() && !unloaded.isEmpty() && time < MAX_BURST_TICKS) {
            columns.addAll(unloaded); // subukan ulit kapag dumating na ang chunk
            unloaded.clear();
            reached = DESTROY_RADIUS - 0.01;
        }
        float next = (float) Math.max(entityData.get(FRONT), reached);
        entityData.set(FRONT, next);
        burn(level, next);
        if (time % 6 == 0) {
            sound(level, SoundEvents.GENERIC_EXPLODE.value(), 14, 0.5F + random.nextFloat() * 0.2F);
            sound(level, SoundEvents.FIRE_AMBIENT, 12, 0.5F);
        }
    }

    /** Isang haligi ng mangkok, kasama ang lahat ng nasa itaas nito. */
    private void carve(ServerLevel level, Column column) {
        BlockPos center = blockPosition();
        double t = column.distance / DESTROY_RADIUS;
        int depth = (int) Math.round(CRATER_DEPTH * Math.sqrt(Math.max(0, 1 - t * t)));
        int floor = Math.max(level.getMinY(), center.getY() - depth);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.x, column.z) - 1;
        if (level.dimensionType().hasCeiling()) { // sa Nether, kuweba at hindi bukas na langit
            top = Math.min(top, center.getY() + depth);
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.x, 0, column.z);
        if (t > 1) { // pader sa labas ng hukay: tubig lang ang hinaharangan
            seal(level, pos, top, center.getY() - CRUST);
            return;
        }
        boolean carved = false;
        for (int y = top; y >= floor; y--) {
            BlockState state = level.getBlockState(pos.setY(y));
            if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0 || !state.getFluidState().isEmpty()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), CLEAR, 0);
                carved = true;
            }
        }
        if (!carved) {
            return;
        }
        seal(level, pos, floor - 1, floor - CRUST);
        pos.setY(floor - 1);
        BlockState ground = level.getBlockState(pos);
        if (ground.isAir() || ground.getDestroySpeed(level, pos) < 0 || !ground.isCollisionShapeFullBlock(level, pos)) {
            return;
        }
        // Mas mainit sa may gilid; walang apoy sa mismong dulo para hindi masunog ang gubat sa labas.
        boolean rim = t > 0.7 && column.distance < DESTROY_RADIUS - 8;
        float roll = random.nextFloat();
        if (roll < (rim ? 0.1F : 0.02F)) {
            level.setBlock(pos, Blocks.MAGMA_BLOCK.defaultBlockState(), CLEAR, 0);
            if (rim && random.nextInt(3) == 0) {
                level.setBlock(pos.setY(floor), Blocks.FIRE.defaultBlockState(), CLEAR, 0);
            }
        } else if (roll < 0.45F) {
            level.setBlock(pos, (roll < 0.25F ? Blocks.BASALT : Blocks.BLACKSTONE).defaultBlockState(), CLEAR, 0);
        }
    }

    /** Ginagawang bato ang tubig at lava sa gilid para hindi bumaha ang buong hukay. */
    private static void seal(ServerLevel level, BlockPos.MutableBlockPos pos, int top, int bottom) {
        for (int y = top; y >= Math.max(bottom, level.getMinY()); y--) {
            if (!level.getBlockState(pos.setY(y)).getFluidState().isEmpty()) {
                level.setBlock(pos, Blocks.BASALT.defaultBlockState(), CLEAR, 0);
            }
        }
    }

    /** Isang tama bawat isa, sa sandaling maabot ng apoy. */
    private void burn(ServerLevel level, double reach) {
        for (LivingEntity victim : victims(level, reach)) {
            Vec3 away = victim.position().subtract(position());
            double distance = away.length();
            if (distance > reach || !burned.add(victim.getId())) {
                continue;
            }
            float near = (float) (1 - distance / DESTROY_RADIUS);
            victim.hurtServer(level, level.damageSources().thrown(this, getOwner()), Mth.lerp(near, EDGE_DAMAGE, CENTER_DAMAGE));
            victim.igniteForSeconds(4);
            Vec3 direction = away.scale(1 / Math.max(distance, 0.5));
            double strength = KNOCKBACK * Math.max(0.25, near);
            carry(victim, new Vec3(direction.x * strength, Math.max(direction.y, 0.4) * strength, direction.z * strength));
        }
    }

    private void melt(ServerLevel level) {
        int reach = (int) RADIUS;
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            if (pos.distToCenterSqr(position()) <= RADIUS * RADIUS) {
                BlockState state = level.getBlockState(pos);
                if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), CLEAR, 0);
                }
            }
        }
    }

    private boolean isAlly(LivingEntity entity) {
        return entity == getOwner() || getOwner() instanceof Player owner && GearServer.isOwn(owner, entity);
    }

    private AABB area(double reach) {
        return new AABB(position(), position()).inflate(reach);
    }

    private List<LivingEntity> victims(ServerLevel level, double reach) {
        return level.getEntitiesOfClass(LivingEntity.class, area(reach),
                victim -> !isAlly(victim) && victim.isAlive() && !victim.isSpectator());
    }

    private static void carry(LivingEntity victim, Vec3 velocity) {
        victim.setDeltaMovement(velocity);
        victim.needsSync = true;
        victim.syncVelocity = true; // para makarating din sa mismong player
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }
}
