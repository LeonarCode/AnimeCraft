package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.titan.Titans;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;

/**
 * Sundalo ng Sky Corps — mga titan lang ang tinutugis, pati ang player na nag-titan. Kumakabit ng cable sa core, umiikot sa
 * likod ng titan, hihiwa, saka sisipa palayo para umulit. Gaganti lang sa iba kapag inatake. Kapag walang titan, nagpapalipat-lipat
 * sa mga puno at bangin, saka nagbabantay mula sa tuktok.
 */
public class SkyCorpsEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> CABLE_TARGET =
            SynchedEntityData.defineId(SkyCorpsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<BlockPos>> SWING_ANCHOR =
            SynchedEntityData.defineId(SkyCorpsEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final int NO_CABLE = -1;
    private static final double CABLE_RANGE = 32;
    private static final double FLIGHT_SPEED = 0.85;
    private static final double SLASH_REACH = 2.4;
    private static final int MAX_FLIGHT_TICKS = 80;
    private static final int RELOAD_TICKS = 30;

    public static final int LEAVE_TICKS = 400;
    private static final int NOT_ENLISTED = -1;

    private int reload = 10;
    private int idle = NOT_ENLISTED;
    private float flight;
    private float previousFlight;
    private float bank;
    private float previousBank;

    public SkyCorpsEntity(EntityType<? extends SkyCorpsEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0) // dagdag pa ang tama ng blade
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CABLE_TARGET, NO_CABLE);
        builder.define(SWING_ANCHOR, Optional.empty());
    }

    /** Kasama sa squad na tinawag para sa isang titan: aalis kapag wala nang tinutugis. */
    public void enlist() {
        idle = 0;
    }

    public boolean isGrappling() {
        return entityData.get(CABLE_TARGET) != NO_CABLE || swingAnchor() != null;
    }

    /** Titan na kinakabitan ng cable, o null; gumagana rin sa client para sa pagguhit. */
    public LivingEntity cableTarget() {
        return entityData.get(CABLE_TARGET) != NO_CABLE && level().getEntity(entityData.get(CABLE_TARGET)) instanceof LivingEntity titan ? titan : null;
    }

    /** Puno o bangin na kinakabitan ng cable habang naglilibot, o null. */
    public BlockPos swingAnchor() {
        return entityData.get(SWING_ANCHOR).orElse(null);
    }

    /** Dulo ng cable sa mundo, sa titan man o sa puno; null kung walang nakakabit. */
    public Vec3 cableEnd(float partialTick) {
        LivingEntity titan = cableTarget();
        BlockPos anchor = swingAnchor();
        return titan != null ? Titans.weakPoint(titan, partialTick) : anchor != null ? Vec3.atCenterOf(anchor) : null;
    }

    /** Hilig ng katawan sa gilid habang lumiliko sa ere, sa degrees; client. */
    public float bank(float partialTick) {
        return Mth.lerp(partialTick, previousBank, bank);
    }

    /** 0 hanggang 1: pose ng paglipad sa client. */
    public float flight(float partialTick) {
        return Mth.lerp(partialTick, previousFlight, flight);
    }

    @Override
    public void tick() {
        super.tick();
        previousFlight = flight;
        flight = Mth.clamp(flight + (isGrappling() ? 0.25F : -0.15F), 0, 1);
        previousBank = bank;
        bank = Mth.lerp(0.2F, bank, Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO) * 4, -40, 40) * flight);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GrappleGoal());
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, LivingEntity.class, 8.0F, 1.1, 1.3, Titans::isPrey)); // hindi lalaban sa paanan
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true) {
            @Override
            public boolean canUse() {
                return !Titans.isPrey(getTarget()) && super.canUse();
            }
        });
        goalSelector.addGoal(4, new SwingGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SkyCorpsEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, false) {
            /** Kita ang higante kahit may puno sa pagitan; laging humihingi ng line of sight ang vanilla. */
            @Override
            protected void findTarget() {
                double range = getFollowDistance();
                target = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range),
                                titan -> Titans.isPrey(titan) && distanceTo(titan) <= range).stream()
                        .min(Comparator.comparingDouble(SkyCorpsEntity.this::distanceToSqr)).orElse(null);
            }

            /** Tao na ulit ang player: wala nang tinutugis. */
            @Override
            public boolean canContinueToUse() {
                return Titans.isPrey(getTarget()) && super.canContinueToUse();
            }
        });
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, SpawnGroupData group) {
        equip(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ODM_BLADE));
        equip(EquipmentSlot.OFFHAND, new ItemStack(ModItems.ODM_BLADE));
        equip(EquipmentSlot.CHEST, new ItemStack(ModItems.VERTICAL_GEAR));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Hindi nahuhulog: ang blade ay hindi totoong item, at ang gear ay ginagawa mula sa Titan Core. */
    private void equip(EquipmentSlot slot, ItemStack stack) {
        setItemSlot(slot, stack);
        setDropChance(slot, 0);
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false; // sinasalo ng gas ng gear ang pagbagsak
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (reload > 0) {
            reload--;
        }
        if (idle == NOT_ENLISTED) {
            return;
        }
        idle = getTarget() == null ? idle + 1 : 0;
        if (idle >= LEAVE_TICKS) { // tapos na ang misyon: aalis ang squad at hindi maiipon sa mundo
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.5), getZ(), 20, 0.3, 0.6, 0.3, 0.05);
            discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("SquadIdle", idle);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        idle = input.getIntOr("SquadIdle", NOT_ENLISTED);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    private void turn(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private final class GrappleGoal extends Goal {
        private int time;
        private int side;
        private boolean done;

        private GrappleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return reload == 0 && !isPassenger() && Titans.isPrey(getTarget()) && distanceTo(getTarget()) < CABLE_RANGE;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && time < MAX_FLIGHT_TICKS && Titans.isPrey(getTarget());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            done = false;
            LivingEntity titan = getTarget();
            Vec3 right = Titans.facing(titan, 1).cross(new Vec3(0, 1, 0));
            side = position().subtract(titan.position()).dot(right) >= 0 ? 1 : -1; // sa mas malapit na gilid iikot
            entityData.set(CABLE_TARGET, titan.getId());
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().add(0, 0.6, 0));
            playSound(SoundEvents.CROSSBOW_SHOOT, 1, 1.4F);
        }

        @Override
        public void tick() {
            LivingEntity titan = getTarget();
            if (!(level() instanceof ServerLevel level) || titan == null) {
                return;
            }
            time++;
            Vec3 core = Titans.weakPoint(titan, 1);
            Vec3 facing = Titans.facing(titan, 1);
            Vec3 body = getBoundingBox().getCenter();
            boolean behind = body.subtract(titan.position()).dot(facing) < -titan.getBbWidth() * 0.6;
            Vec3 goal = behind ? core.subtract(facing.scale(1.6))
                    : core.add(facing.cross(new Vec3(0, 1, 0)).scale(side * titan.getBbWidth() * 1.4)).subtract(facing.scale(2.2));
            Vec3 wanted = goal.subtract(body);
            wanted = wanted.normalize().scale(Math.min(FLIGHT_SPEED, 0.2 + wanted.length() * 0.4));
            setDeltaMovement(getDeltaMovement().lerp(wanted, 0.3));
            needsSync = true;

            Vec3 look = (behind ? core : goal).subtract(body);
            float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
            turn(yaw);
            getLookControl().setLookAt(core);
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.45), getZ(), 1, 0.05, 0.05, 0.05, 0.02); // gas

            if (behind && body.distanceTo(core) < SLASH_REACH) {
                slash(level, titan, core, facing);
            }
        }

        private void slash(ServerLevel level, LivingEntity titan, Vec3 core, Vec3 facing) {
            swingForAttack(InteractionHand.MAIN_HAND);
            doHurtTarget(level, titan);
            Vec3 at = core.subtract(facing.scale(0.6));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 3, 0.5, 0.4, 0.5, 0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.5F, 1.3F);
            setDeltaMovement(facing.scale(-0.7).add(0, 0.45, 0)); // sipa palayo
            needsSync = true;
            done = true;
        }

        @Override
        public void stop() {
            entityData.set(CABLE_TARGET, NO_CABLE);
            reload = RELOAD_TICKS;
        }
    }

    /** Paglilibot sa ere: sunod-sunod na kabit sa mga puno at bangin, saka dadapo sa tuktok para magbantay. */
    private final class SwingGoal extends Goal {
        private static final double RANGE = 28;
        private static final double NEAREST = 6;
        private static final int RAYS = 64;
        private static final int CLEARANCE = 4; // gaano kataas mula sa lupa ang kakabitan
        private static final int HOP_TICKS = 45;
        private static final int CLIMB_TICKS = 90;
        private static final int TOP_SEARCH = 16;
        private static final double SPEED = 0.72;

        private enum Phase { SWING, CLIMB, WATCH, DONE }

        private Phase phase;
        private int time;
        private int hops;
        private int side;
        private int rest;
        private Vec3 pass;
        private BlockPos top;

        private SwingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || isPassenger() || isLeashed() || --rest > 0) {
                return false;
            }
            rest = reducedTickDelay(30);
            Vec3 ahead = Vec3.directionFromRotation(0, random.nextFloat() * 360);
            return hook(ahead, 180);
        }

        @Override
        public boolean canContinueToUse() {
            return phase != Phase.DONE && getTarget() == null && !isPassenger();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            hops = 3 + random.nextInt(4);
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().add(0, 0.55, 0));
        }

        @Override
        public void tick() {
            time++;
            switch (phase) {
                case SWING -> swing();
                case CLIMB -> climb();
                case WATCH -> {
                    if (time % 45 == 0) { // tumatanaw sa iba't ibang direksyon
                        Vec3 far = getEyePosition().add(Vec3.directionFromRotation(10, getYRot() + 60 + random.nextInt(120)).scale(20));
                        getLookControl().setLookAt(far.x, far.y, far.z);
                    }
                    if (time > 140) {
                        phase = Phase.DONE;
                    }
                }
                case DONE -> {
                }
            }
        }

        @Override
        public void stop() {
            entityData.set(SWING_ANCHOR, Optional.empty());
            rest = reducedTickDelay(60 + random.nextInt(140));
        }

        private void swing() {
            Vec3 body = getBoundingBox().getCenter();
            Vec3 wanted = pass.subtract(body);
            if (wanted.length() < 2.2 || time > HOP_TICKS || horizontalCollision && time > 12) {
                Vec3 ahead = getDeltaMovement().multiply(1, 0, 1);
                if (horizontalCollision) { // sisipa mula sa pader
                    ahead = body.subtract(Vec3.atCenterOf(swingAnchor())).multiply(1, 0, 1);
                    setDeltaMovement(ahead.normalize().scale(0.4).add(0, 0.5, 0));
                }
                if (--hops <= 0 || !hook(ahead, 80) && !hook(ahead, 180)) {
                    land();
                }
                return;
            }
            // Bumabagsak muna saka hinahatak pataas, parang palawit.
            double sag = Math.cos(Math.min(1, time / 18.0) * Math.PI) * -0.22;
            fly(wanted.normalize().scale(Math.min(SPEED, 0.3 + time * 0.05)).add(0, sag, 0), 0.22);
        }

        private void climb() {
            Vec3 body = getBoundingBox().getCenter();
            Vec3 peak = Vec3.atBottomCenterOf(top).add(0, getBbHeight() / 2, 0);
            Vec3 flat = peak.subtract(body).multiply(1, 0, 1);
            if (onGround() && getY() >= top.getY() - 0.6) {
                entityData.set(SWING_ANCHOR, Optional.empty());
                setDeltaMovement(Vec3.ZERO);
                phase = Phase.WATCH;
                time = 0;
                return;
            }
            if (time > CLIMB_TICKS) { // may nakaharang: bibitaw na lang
                phase = Phase.DONE;
                return;
            }
            boolean over = flat.length() < 0.8;
            boolean below = getY() < top.getY() + (over ? -0.05 : 0.4);
            Vec3 across = flat.length() < 0.15 ? Vec3.ZERO : flat.normalize().scale(Math.min(0.4, flat.length() * 0.3));
            if (below && flat.length() < 3) {
                across = across.scale(horizontalCollision || verticalCollision ? -0.6 : 0); // paakyat muna sa labas ng dahon
            }
            fly(across.add(0, below ? 0.5 : over ? -0.3 : 0.02, 0), 0.3);
        }

        private void fly(Vec3 wanted, double grip) {
            setDeltaMovement(getDeltaMovement().lerp(wanted, grip));
            resetFallDistance();
            needsSync = true;
            Vec3 motion = getDeltaMovement();
            if (motion.horizontalDistance() > 0.1) {
                turn(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-motion.x, motion.z)), 18));
            }
            if (level() instanceof ServerLevel level && time % 2 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.45), getZ(), 1, 0.05, 0.05, 0.05, 0.02); // gas
            }
        }

        /** Hahanap ng mataas na kakabitan sa loob ng spread (degrees) mula sa ahead; mas gusto ang malayo at nasa unahan. */
        private boolean hook(Vec3 ahead, float spread) {
            Vec3 eye = getEyePosition();
            float yaw = (float) Math.toDegrees(Math.atan2(-ahead.x, ahead.z));
            BlockHitResult best = null;
            double bestScore = 0;
            for (int i = 0; i < RAYS; i++) {
                float turn = (random.nextFloat() * 2 - 1) * spread;
                Vec3 way = Vec3.directionFromRotation(12 - random.nextFloat() * 47, yaw + turn);
                Vec3 end = eye.add(way.scale(RANGE));
                if (!level().hasChunkAt(BlockPos.containing(end)) || !level().hasChunkAt(BlockPos.containing(eye.lerp(end, 0.5)))) {
                    continue;
                }
                BlockHitResult hit = level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, SkyCorpsEntity.this));
                double distance = hit.getLocation().distanceTo(eye);
                double score = distance * (1 - Math.abs(turn) / 400);
                if (hit.getType() == HitResult.Type.BLOCK && distance >= NEAREST && score > bestScore && isHigh(hit)) {
                    best = hit;
                    bestScore = score;
                }
            }
            if (best == null) {
                return false;
            }
            side = side == 1 ? -1 : 1; // salitan ang gilid para paliko-liko sa mga puno
            Vec3 along = best.getLocation().subtract(eye).multiply(1, 0, 1).normalize();
            Vec3 beside = best.getLocation().add(along.cross(new Vec3(0, 1, 0)).scale(side * 2.4)).add(0, -0.8, 0);
            pass = level().noCollision(getBoundingBox().move(beside.subtract(getBoundingBox().getCenter()))) ? beside
                    : best.getLocation().add(Vec3.atLowerCornerOf(best.getDirection().getUnitVec3i()).scale(1.6));
            entityData.set(SWING_ANCHOR, Optional.of(best.getBlockPos()));
            phase = Phase.SWING;
            time = 0;
            playSound(SoundEvents.CROSSBOW_SHOOT, 0.7F, 1.4F);
            return true;
        }

        /** Gilid ng puno o bangin: bangin ang nasa harap nito, hindi lupa. */
        private boolean isHigh(BlockHitResult hit) {
            if (hit.getDirection() == Direction.UP || !level().getFluidState(hit.getBlockPos()).isEmpty()
                    || level().getBlockState(hit.getBlockPos()).is(Blocks.BARRIER)) {
                return false;
            }
            BlockPos front = hit.getDirection() == Direction.DOWN ? hit.getBlockPos().below() : hit.getBlockPos().relative(hit.getDirection());
            for (int down = 0; down <= CLEARANCE; down++) {
                if (!level().getBlockState(front.below(down)).getCollisionShape(level(), front.below(down)).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        /** Sa tuktok ng huling kinabitan dadapo kung may espasyo. */
        private void land() {
            BlockPos anchor = swingAnchor();
            phase = Phase.DONE;
            for (int up = 1; up <= TOP_SEARCH; up++) {
                BlockPos pos = anchor.above(up);
                if (level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()
                        && level().getBlockState(pos.above()).getCollisionShape(level(), pos.above()).isEmpty()
                        && !level().getBlockState(pos.below()).getCollisionShape(level(), pos.below()).isEmpty()) {
                    boolean open = level().canSeeSky(pos);
                    if (open || phase == Phase.DONE) { // ang puwang sa loob ng mga dahon ay kapag wala nang iba
                        top = pos;
                        phase = Phase.CLIMB;
                    }
                    if (open) {
                        break;
                    }
                }
            }
            if (phase == Phase.CLIMB) {
                time = 0;
                entityData.set(SWING_ANCHOR, Optional.of(top.below()));
            }
        }
    }
}
