package com.leonard.animecraft.entity;

import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Tenroot: halimaw na ugat na may sampung buntot at iisang pulang mata. Kapag iginapos ng Pale Empress ay
 * nagiging higanteng puno na nagbubunga; ang kakain ng bunga ang magmamana ng lakas nito.
 */
public class TenrootEntity extends Monster {
    public enum Phase {
        BEAST(0), SEALED(60), GROWING(140), RIPE(40), EATEN(240);

        /** Ilang tick bago lumipat sa kasunod. */
        public final int length;

        Phase(int length) {
            this.length = length;
        }
    }

    public enum Attack {NONE, SWEEP, BOMB}

    public static final int SWEEP_WINDUP = 20;
    public static final int BOMB_WINDUP = 45;
    /** Kung kailan lumilitaw ang bunga habang tumutubo ang puno. */
    public static final int FRUIT_AT = 100;
    public static final double TREE_HEIGHT = 24;
    private static final int RECOVER = 14;
    private static final double SWEEP_RADIUS = 10;
    private static final float SWEEP_DAMAGE = 14;
    private static final float TREE_HEALTH = 150;
    private static final EntityDimensions TREE = EntityDimensions.fixed(5, 20);

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(TenrootEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIME = SynchedEntityData.defineId(TenrootEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK = SynchedEntityData.defineId(TenrootEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossBar = new ServerBossEvent(getUUID(), getDisplayName(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int attackTime;
    private int cooldown = 40;
    private int lastTouched; // huling tick na may gumagapos o kumakain
    private int previousTime;
    private int shownTime;
    private Phase shownPhase = Phase.BEAST;

    public TenrootEntity(EntityType<? extends TenrootEntity> type, Level level) {
        super(type, level);
        xpReward = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 2.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    /** Sa ibabaw at sa dilim; napakabihira, isa lang sa bawat sampung subok ang tuloy. */
    public static boolean canSpawn(EntityType<TenrootEntity> type, ServerLevelAccessor level,
                                   EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return random.nextInt(10) == 0 && checkSurfaceMonstersSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 0);
        builder.define(TIME, 0);
        builder.define(ATTACK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // --- Yugto ---

    public Phase phase() {
        return Phase.values()[entityData.get(PHASE)];
    }

    /** Tick mula nang magsimula ang kasalukuyang yugto. */
    public float phaseTime(float partialTick) {
        return Mth.lerp(partialTick, previousTime, shownTime);
    }

    public boolean isTree() {
        return phase().ordinal() >= Phase.GROWING.ordinal();
    }

    private void enter(Phase phase, int time) {
        entityData.set(PHASE, phase.ordinal());
        entityData.set(TIME, time);
        lastTouched = tickCount;
        if (phase != Phase.BEAST) {
            entityData.set(ATTACK, 0);
            attackTime = 0;
            setTarget(null);
            getNavigation().stop();
        }
        refreshDimensions();
    }

    /** Tinatawag bawat tick ng gumagapos; kapag huminto siya, makakawala ang halimaw. */
    public void seal() {
        if (phase() == Phase.BEAST) {
            enter(Phase.SEALED, 0);
            playSound(SoundEvents.WARDEN_ROAR, 4, 0.5F);
        } else if (phase() == Phase.SEALED) {
            lastTouched = tickCount;
        }
    }

    /** Tinatawag bawat tick ng kumakain; true kapag naubos na ang bunga. */
    public boolean bite() {
        if (phase() != Phase.RIPE) {
            return false;
        }
        lastTouched = tickCount;
        int time = entityData.get(TIME) + 1;
        if (time >= Phase.RIPE.length) {
            enter(Phase.EATEN, 0);
            return true;
        }
        entityData.set(TIME, time);
        return false;
    }

    /** Kinabibitinan ng bunga, sa harap ng puno. */
    public Vec3 fruit(float partialTick) {
        return getPosition(partialTick).add(facing(partialTick).scale(6.5)).add(0, 12.5, 0);
    }

    public Vec3 facing(float partialTick) {
        return Vec3.directionFromRotation(0, Mth.rotLerp(partialTick, yBodyRotO, yBodyRot));
    }

    public Vec3 eye(float partialTick) {
        return getPosition(partialTick).add(facing(partialTick).scale(4.4)).add(0, 5.6, 0);
    }

    /** Pinag-iipunan ng itim na bomba. */
    public Vec3 mouth(float partialTick) {
        return getPosition(partialTick).add(facing(partialTick).scale(6)).add(0, 5, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && isAlive()) {
            develop(level);
        }
        int time = entityData.get(TIME);
        previousTime = shownPhase == phase() ? shownTime : time;
        shownPhase = phase();
        shownTime = time;
        attackTime = attack() == Attack.NONE ? 0 : attackTime + 1;
    }

    private void develop(ServerLevel level) {
        bossBar.setProgress(getHealth() / getMaxHealth());
        Phase phase = phase();
        int time = entityData.get(TIME);
        boolean abandoned = tickCount - lastTouched > 5;
        switch (phase) {
            case BEAST -> {
            }
            case SEALED -> {
                if (abandoned) {
                    enter(Phase.BEAST, 0);
                    cooldown = 10;
                    playSound(SoundEvents.WARDEN_ROAR, 4, 0.7F);
                } else if (time + 1 >= phase.length) {
                    enter(Phase.GROWING, 0);
                    setHealth(Math.min(getHealth(), TREE_HEALTH));
                    playSound(SoundEvents.END_PORTAL_SPAWN, 3, 0.5F);
                } else {
                    entityData.set(TIME, time + 1);
                    if (time % 12 == 0) {
                        playSound(SoundEvents.CHAIN_PLACE, 3, 0.5F);
                    }
                }
            }
            case GROWING -> {
                if (time % 6 == 0) {
                    playSound(SoundEvents.WOOD_BREAK, 3, 0.4F);
                    playSound(SoundEvents.ROOTED_DIRT_BREAK, 3, 0.5F);
                }
                BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, ground());
                level.sendParticles(dirt, getX(), getY() + 0.3, getZ(), 30, 4, 0.3, 4, 0.2);
                double height = TREE_HEIGHT * Math.min(1, time / (double) FRUIT_AT);
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + height, getZ(), 10, 2.5, 1.5, 2.5, 0);
                if (time == FRUIT_AT) {
                    playSound(SoundEvents.BEACON_ACTIVATE, 4, 0.6F);
                }
                if (time + 1 >= phase.length) {
                    enter(Phase.RIPE, 0);
                } else {
                    entityData.set(TIME, time + 1);
                }
            }
            case RIPE -> {
                if (abandoned && time > 0) {
                    entityData.set(TIME, 0); // hindi natapos ang pagkain
                }
            }
            case EATEN -> {
                level.sendParticles(ParticleTypes.ASH, getX(), getY() + 12, getZ(), 12, 4, 7, 4, 0.02);
                if (time + 1 >= phase.length) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PALE_OAK_WOOD.defaultBlockState()),
                            getX(), getY() + 8, getZ(), 400, 2.5, 6, 2.5, 0.1);
                    playSound(SoundEvents.WOOD_BREAK, 3, 0.5F);
                    discard();
                } else {
                    entityData.set(TIME, time + 1);
                }
            }
        }
    }

    private BlockState ground() {
        BlockState state = getBlockStateOn();
        return state.isAir() ? Blocks.DIRT.defaultBlockState() : state;
    }

    /** Nakaugat o nakagapos: walang AI at walang galaw. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || phase() != Phase.BEAST;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isTree() ? TREE : super.getDefaultDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (PHASE.equals(accessor)) {
            refreshDimensions();
        }
        if (ATTACK.equals(accessor)) {
            attackTime = 0;
        }
    }

    // --- Laban ---

    public Attack attack() {
        return Attack.values()[entityData.get(ATTACK)];
    }

    public float attackTime(float partialTick) {
        return attack() == Attack.NONE ? 0 : attackTime + partialTick;
    }

    public void start(Attack attack) {
        attackTime = 0;
        entityData.set(ATTACK, attack.ordinal());
        getNavigation().stop();
        playSound(attack == Attack.BOMB ? SoundEvents.WARDEN_SONIC_CHARGE : SoundEvents.RAVAGER_ROAR, 3, 0.5F);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        if (attack() == Attack.SWEEP) {
            if (attackTime == SWEEP_WINDUP) {
                slam(level);
            }
            if (attackTime >= SWEEP_WINDUP + RECOVER) {
                finish(25);
            }
            return;
        }
        if (attack() == Attack.BOMB) {
            if (target == null || !target.isAlive()) {
                finish(20);
                return;
            }
            face(target, 6);
            if (attackTime == BOMB_WINDUP) {
                Vec3 mouth = mouth(1);
                RootBombEntity.launch(level, this, mouth, target.getBoundingBox().getCenter().subtract(mouth), 1.1, 5, 24);
                playSound(SoundEvents.WARDEN_SONIC_BOOM, 4, 0.6F);
            }
            if (attackTime >= BOMB_WINDUP + RECOVER) {
                finish(50);
            }
            return;
        }
        if (target == null || !target.isAlive()) {
            return;
        }
        getLookControl().setLookAt(target, 10, 30);
        double distance = position().subtract(target.position()).horizontalDistance();
        if (distance > SWEEP_RADIUS * 0.6) {
            if (tickCount % 10 == 0) {
                getNavigation().moveTo(target, 1);
            }
        } else {
            getNavigation().stop();
            face(target, 8);
        }
        if (--cooldown <= 0) {
            boolean near = distance < SWEEP_RADIUS - 1 && target.getY() - getY() < 6;
            if (near && random.nextInt(4) > 0) {
                start(Attack.SWEEP);
            } else if (getSensing().hasLineOfSight(target)) {
                start(Attack.BOMB);
            }
        }
    }

    private void finish(int rest) {
        entityData.set(ATTACK, 0);
        attackTime = 0;
        cooldown = rest + random.nextInt(20);
    }

    private void face(LivingEntity target, float speed) {
        Vec3 path = target.position().subtract(position());
        setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-path.x, path.z)), speed));
        yBodyRot = getYRot();
        getLookControl().setLookAt(target, 30, 40);
    }

    /** Sabay-sabay na bumabagsak ang sampung buntot sa buong paligid. */
    private void slam(ServerLevel level) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground());
        for (int tail = 0; tail < 10; tail++) {
            double angle = tail * Math.PI / 5;
            for (double out = 3; out <= SWEEP_RADIUS; out += 1.4) {
                level.sendParticles(dust, getX() + Math.cos(angle) * out, getY() + 0.2, getZ() + Math.sin(angle) * out, 8, 0.5, 0.2, 0.5, 0.2);
            }
        }
        playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 4, 0.5F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position().add(0, 5, 0)).inflate(SWEEP_RADIUS, 1, SWEEP_RADIUS),
                entity -> isPrey(this, entity))) {
            Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1);
            if (away.length() <= SWEEP_RADIUS && strike(level, this, victim, SWEEP_DAMAGE)) {
                Vec3 push = away.normalize().scale(1.1);
                victim.setDeltaMovement(push.x, 0.7, push.z);
                victim.needsSync = true;
                victim.syncVelocity = true;
            }
        }
    }

    /** Kaaway lang ng umaatake; hindi nadadamay ang kapwa halimaw. */
    static boolean isPrey(LivingEntity attacker, LivingEntity entity) {
        if (entity == attacker || !entity.isAlive() || entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        return attacker instanceof Monster monster && entity == monster.getTarget() || !(entity instanceof Enemy);
    }

    static boolean strike(ServerLevel level, LivingEntity attacker, LivingEntity victim, float damage) {
        ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
        return PaleEmpressEntity.wound(level, victim, attacker.damageSources().mobAttack(attacker), damage);
    }

    // --- Save, boss bar at tunog ---

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Phase", phase().ordinal());
        output.putInt("PhaseTime", entityData.get(TIME));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        int phase = Mth.clamp(input.getIntOr("Phase", 0), 0, Phase.values().length - 1);
        enter(Phase.values()[phase], input.getIntOr("PhaseTime", 0));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public float getVoicePitch() {
        return 0.45F;
    }

    @Override
    protected float getSoundVolume() {
        return 3;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTree() ? SoundEvents.CREAKING_AMBIENT : SoundEvents.WARDEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isTree() ? SoundEvents.WOOD_HIT : SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WARDEN_STEP, 3, 0.4F);
    }
}
