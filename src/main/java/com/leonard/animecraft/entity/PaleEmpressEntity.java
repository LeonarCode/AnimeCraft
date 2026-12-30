package com.leonard.animecraft.entity;

import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Pale Empress: lumulutang na puting babae. Umiikot sa itaas ng target habang nagpapaputok ng
 * itim na tungkod, o pinapahaba ang buhok para hulihin at hilahin ito palapit.
 */
public class PaleEmpressEntity extends Monster {
    public enum Action {NONE, RODS, HAIR, SEAL, EAT, ORB}

    public static final int HAIR_REACH_TICKS = 10; // tagal bago umabot ang buhok
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(PaleEmpressEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VICTIM =
            SynchedEntityData.defineId(PaleEmpressEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> ASCENDED =
            SynchedEntityData.defineId(PaleEmpressEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int ORB_WINDUP = 40;
    private static final double SIGHT = 48; // abot ng tingin sa Tenroot
    private static final double SEAL_RANGE = 18;
    private static final int GIVE_UP = 1200;
    private static final int ROD_WINDUP = 14;
    private static final int ROD_EVERY = 4;
    private static final int ROD_COUNT = 5;
    private static final double ROD_SPEED = 1.2;
    private static final int HAIR_TICKS = 42;
    private static final double HAIR_RANGE = 13;
    private static final float HAIR_DAMAGE = 3;
    private static final float BREAK_FREE_DAMAGE = 6;
    private static final double ORBIT = 6;
    private static final double HEIGHT = 3.5;
    private static final double DRAGON_SIGHT = 100; // malawak ang ikot ng Ender Dragon

    private final ServerBossEvent bossBar = new ServerBossEvent(getUUID(), getDisplayName(),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
    private int time;
    private int cooldown = 40;
    private double orbit = random.nextDouble() * Math.PI * 2;
    private int orbitDirection = 1;
    private Vec3 wander;
    private float hair;
    private float previousHair;
    private float aim;
    private float previousAim;
    private int shownVictim = -1;
    private TenrootEntity quarry;
    private int ritualTime;
    private int searchDelay;
    private int orbTime;
    private int boundAt = -100;

    public PaleEmpressEntity(EntityType<? extends PaleEmpressEntity> type, Level level) {
        super(type, level);
        xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    /** Sa ibabaw at sa dilim, pero isa lang sa bawat apat na subok ang tuloy. */
    public static boolean canSpawn(EntityType<PaleEmpressEntity> type, ServerLevelAccessor level,
                                   EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return random.nextInt(4) == 0 && checkSurfaceMonstersSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, 0);
        builder.define(VICTIM, -1);
        builder.define(ASCENDED, false);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    /** Nahuhuli ng buhok; nananatili sa client habang umuurong ang buhok. */
    public LivingEntity hairVictim() {
        return level().getEntity(level().isClientSide() ? shownVictim : entityData.get(VICTIM)) instanceof LivingEntity victim ? victim : null;
    }

    /** 0 hanggang 1: haba ng buhok papunta sa biktima. */
    public float hair(float partialTick) {
        return Mth.lerp(partialTick, previousHair, hair);
    }

    /** 0 hanggang 1: pagtaas ng kamay habang nagpapaputok. */
    public float aim(float partialTick) {
        return Mth.lerp(partialTick, previousAim, aim);
    }

    public void startRods() {
        begin(Action.RODS, -1);
        playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 1.3F);
    }

    public void startHair(LivingEntity victim) {
        begin(Action.HAIR, victim.getId());
        playSound(SoundEvents.BREEZE_INHALE, 1.5F, 0.7F);
    }

    /** Nakakain na ng bunga ng Tenroot. */
    public boolean isAscended() {
        return entityData.get(ASCENDED);
    }

    public void startOrb() {
        begin(Action.ORB, -1);
        playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.8F);
    }

    /** Hinihigop ng Gravity Tomb: walang magawa at hindi masasaktan. Inuulit bawat tick. */
    void bind() {
        boundAt = tickCount;
    }

    private boolean isBound() {
        return tickCount - boundAt < 5;
    }

    /** Nakaselyo na sa buwan: patay siya para sa laro, at sa paanan ng nagselyo ang mga naiwan niya. */
    void entomb(ServerLevel level, Vec3 spoils, DamageSource source) {
        boundAt = -100;
        setPos(spoils);
        ((DamageCooldownAccessor) this).animecraft$setDamageCooldown(0);
        hurtServer(level, source, Float.MAX_VALUE);
        discard();
    }

    /** 0 hanggang 1 habang nag-iipon ng itim na bola. */
    public float orbCharge(float partialTick) {
        return action() == Action.ORB ? Mth.clamp((orbTime + partialTick) / ORB_WINDUP, 0.02F, 1) : 0;
    }

    /** Pinag-iipunan ng itim na bola, sa ibabaw ng ulo. */
    public Vec3 orb(float partialTick) {
        return getPosition(partialTick).add(0, 5, 0);
    }

    /** Tenroot na iginagapos o kinakainan, para sa mga tanikala sa client. */
    public TenrootEntity captive() {
        return action() == Action.SEAL && level().getEntity(entityData.get(VICTIM)) instanceof TenrootEntity tenroot ? tenroot : null;
    }

    private void begin(Action action, int victim) {
        time = 0;
        entityData.set(ACTION, action.ordinal());
        entityData.set(VICTIM, victim);
    }

    private void rest(int ticks) {
        begin(Action.NONE, -1);
        cooldown = ticks;
    }

    @Override
    public void tick() {
        super.tick();
        previousHair = hair;
        previousAim = aim;
        orbTime = action() == Action.ORB ? orbTime + 1 : 0;
        if (entityData.get(VICTIM) >= 0) {
            shownVictim = entityData.get(VICTIM);
        }
        hair = Mth.clamp(hair + (action() == Action.HAIR ? 1.0F / HAIR_REACH_TICKS : -0.12F), 0, 1);
        aim = Mth.clamp(aim + (action() == Action.RODS || action() == Action.SEAL || action() == Action.EAT ? 0.12F : -0.12F), 0, 1);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (isBound()) {
            setTarget(null);
            if (action() != Action.NONE) {
                rest(20);
            }
            return;
        }
        if (isAscended() && tickCount % 10 == 0) {
            heal(1);
        }
        if (!isAscended() && ritual(level)) {
            time++;
            return; // nakatuon sa puno, hindi muna lumalaban
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            if (action() != Action.NONE && action() != Action.HAIR) {
                rest(20);
            }
            target = null;
        }
        fly(level, target);
        time++;
        switch (action()) {
            case NONE -> {
                if (target != null && --cooldown <= 0 && getSensing().hasLineOfSight(target)) {
                    if (isAscended() && random.nextInt(3) == 0) {
                        startOrb();
                    } else if (!(target instanceof EnderDragon) && distanceTo(target) < HAIR_RANGE - 1 && random.nextInt(5) < 2) {
                        startHair(target);
                    } else {
                        startRods();
                    }
                }
            }
            case RODS -> rods(level, target);
            case HAIR -> hold(level);
            case ORB -> hurl(level, target);
            default -> rest(20); // naputol ang ritwal
        }
    }

    // --- Ritwal: Tenroot -> puno -> bunga ---

    /** true habang may inaasikasong Tenroot. */
    private boolean ritual(ServerLevel level) {
        if (quarry != null && (!quarry.isAlive() || quarry.phase() == TenrootEntity.Phase.EATEN || ++ritualTime > GIVE_UP
                || distanceTo(quarry) > SIGHT * 1.5)) {
            quarry = null;
            searchDelay = 100;
            rest(20);
        }
        if (quarry == null) {
            if (--searchDelay > 0) {
                return false;
            }
            searchDelay = 10;
            quarry = level.getEntitiesOfClass(TenrootEntity.class, getBoundingBox().inflate(SIGHT),
                            tenroot -> tenroot.isAlive() && tenroot.phase() != TenrootEntity.Phase.EATEN && hasLineOfSight(tenroot))
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (quarry == null) {
                return false;
            }
            ritualTime = 0;
            begin(Action.NONE, -1);
            playSound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 2, 1.2F);
        }
        Vec3 out = position().subtract(quarry.position()).multiply(1, 0, 1);
        out = out.lengthSqr() < 0.01 ? quarry.facing(1) : out.normalize();
        getLookControl().setLookAt(quarry.getX(), quarry.getY() + 6, quarry.getZ());
        switch (quarry.phase()) {
            case BEAST, SEALED -> {
                Vec3 goal = quarry.position().add(out.scale(13)).add(0, 6, 0);
                glide(goal, quarry.position().subtract(position()), 0.45, 20);
                if (position().subtract(quarry.position()).horizontalDistance() < SEAL_RANGE && hasLineOfSight(quarry)) {
                    if (action() != Action.SEAL) {
                        begin(Action.SEAL, quarry.getId());
                        playSound(SoundEvents.EVOKER_PREPARE_WOLOLO, 3, 0.7F);
                    }
                    quarry.seal();
                } else if (action() == Action.SEAL) {
                    begin(Action.NONE, -1);
                }
            }
            case GROWING -> {
                if (action() != Action.NONE) {
                    begin(Action.NONE, -1);
                }
                glide(quarry.position().add(quarry.facing(1).scale(14)).add(0, 12, 0), quarry.position().subtract(position()), 0.3, 20);
            }
            default -> {
                Vec3 fruit = quarry.fruit(1);
                Vec3 spot = fruit.add(quarry.facing(1).scale(1.3)).subtract(0, getEyeHeight(), 0);
                glide(spot, fruit.subtract(position()), 0.4, 20);
                if (position().distanceTo(spot) < 1.2) {
                    if (action() != Action.EAT) {
                        begin(Action.EAT, quarry.getId());
                    }
                    if (time % 6 == 0) {
                        playSound(SoundEvents.GENERIC_EAT.value(), 1.5F, 0.8F);
                        level.sendParticles(ParticleTypes.CRIMSON_SPORE, fruit.x, fruit.y, fruit.z, 12, 0.4, 0.4, 0.4, 0);
                    }
                    if (quarry.bite()) {
                        ascend(level);
                    }
                } else if (action() == Action.EAT) {
                    begin(Action.NONE, -1);
                }
            }
        }
        return true;
    }

    /** Minamana ang lakas ng Tenroot: ikatlong mata, 500 HP, at mas mabibigat na atake. */
    public void ascend(ServerLevel level) {
        quarry = null;
        entityData.set(ASCENDED, true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        getAttribute(Attributes.ARMOR).setBaseValue(14);
        setHealth(getMaxHealth());
        xpReward = 250;
        showPower();
        rest(30);
        playSound(SoundEvents.WITHER_SPAWN, 4, 1.2F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 160, 0.4, 0.8, 0.4, 0.5);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10), entity -> TenrootEntity.isPrey(this, entity))) {
            Vec3 push = near.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.4);
            near.setDeltaMovement(push.x, 0.5, push.z);
            near.needsSync = true;
            near.syncVelocity = true;
        }
    }

    /** Pula na ang boss bar at dumidilim ang langit. */
    private void showPower() {
        // May mga katapat na siya.
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Warden.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, WitherBoss.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ElementalDragonEntity.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, EnderDragon.class, true) {
            @Override
            protected double getFollowDistance() {
                return DRAGON_SIGHT;
            }
        });
        bossBar.setName(getDisplayName());
        bossBar.setColor(BossEvent.BossBarColor.RED);
        bossBar.setDarkenScreen(true);
        bossBar.setCreateWorldFog(true);
    }

    @Override
    protected Component getTypeName() {
        return isAscended() ? Component.translatable("entity.animecraft.pale_empress.ascended") : super.getTypeName();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Ascended", isAscended());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (input.getBooleanOr("Ascended", false)) {
            entityData.set(ASCENDED, true);
            xpReward = 250;
            showPower();
        }
    }

    // --- Lipad ---

    private void fly(ServerLevel level, LivingEntity target) {
        Vec3 goal;
        Vec3 face;
        if (target != null) {
            if (random.nextInt(100) == 0 || horizontalCollision) {
                orbitDirection = -orbitDirection;
            }
            orbit += 0.03 * orbitDirection;
            double wide = ORBIT + Math.max(0, target.getBbWidth() / 2 - 1); // labas sa katawan at pakpak ng malalaki
            goal = target.position().add(Math.cos(orbit) * wide, HEIGHT + Math.sin(tickCount * 0.07) * 0.6, Math.sin(orbit) * wide);
            face = target.getBoundingBox().getCenter().subtract(getEyePosition());
            getLookControl().setLookAt(target, 60, 60);
        } else {
            if (wander == null || tickCount % 120 == 0) {
                Vec3 spot = position().add((random.nextDouble() - 0.5) * 16, 0, (random.nextDouble() - 0.5) * 16);
                wander = above(level, spot);
                if (wander == null || level.clip(new ClipContext(getEyePosition(), wander, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) { // void o may pader sa daan
                    Vec3 here = above(level, position());
                    wander = here == null ? position() : here;
                }
            }
            goal = wander;
            face = goal.subtract(position());
        }
        // Halos nakatigil habang hawak ng buhok ang biktima.
        glide(goal, face, action() == Action.HAIR ? 0.06 : target == null ? 0.12 : isAscended() ? 0.5 : 0.34, target == null ? 4 : 20);
    }

    private void glide(Vec3 goal, Vec3 face, double speed, float turn) {
        Vec3 offset = goal.subtract(position());
        Vec3 wanted = offset.length() < 0.5 ? Vec3.ZERO : offset.normalize().scale(Math.min(speed, offset.length() * 0.12));
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.18));
        if (face.horizontalDistanceSqr() > 0.05) {
            float yaw = (float) Math.toDegrees(Math.atan2(-face.x, face.z));
            setYRot(Mth.approachDegrees(getYRot(), yaw, turn));
            yBodyRot = getYRot();
        }
    }

    /** Lulutangang puwesto sa ibabaw ng lupa; null kapag walang lupa sa ilalim. */
    private Vec3 above(ServerLevel level, Vec3 spot) {
        HitResult ground = level.clip(new ClipContext(spot.add(0, 1, 0), spot.subtract(0, 24, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        return ground.getType() == HitResult.Type.MISS ? null
                : ground.getLocation().add(0, 2.5 + random.nextDouble() * 1.5, 0);
    }

    /** Laging lumilipad, kahit walang NoGravity sa data na nilo-load (hal. /summon). */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    // --- Mga atake ---

    /** Bahagi lang ng katawan ang natatamaan sa Ender Dragon; ibinabalik ang mismong dragon. */
    static Entity whole(Entity hit) {
        return hit instanceof EnderDragonPart part ? part.parentMob : hit;
    }

    /** Player o pagsabog lang ang nakakasakit sa Ender Dragon, kaya pagsabog ang turing sa atake rito. */
    static boolean wound(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        return victim instanceof EnderDragon dragon
                ? dragon.hurt(level, dragon.head, dragon.damageSources().explosion(source.getDirectEntity(), source.getEntity()), amount)
                : victim.hurtServer(level, source, amount);
    }

    private void rods(ServerLevel level, LivingEntity target) {
        if (target == null) {
            return;
        }
        Vec3 palm = palm(target);
        level.sendParticles(ParticleTypes.SMOKE, palm.x, palm.y, palm.z, 3, 0.1, 0.1, 0.1, 0.01);
        int shot = time - ROD_WINDUP;
        if (shot >= 0 && shot % ROD_EVERY == 0) {
            Vec3 aim = target.getBoundingBox().getCenter().subtract(palm);
            int fan = isAscended() ? 1 : 0; // tig-tatlo kapag Ascended
            for (int i = -fan; i <= fan; i++) {
                BlackRodEntity rod = new BlackRodEntity(level, this, palm);
                Vec3 line = aim.yRot(i * 0.16F);
                rod.shoot(line.x, line.y, line.z, (float) ROD_SPEED * (1 + fan * 0.35F), 3);
                level.addFreshEntity(rod);
            }
            playSound(SoundEvents.TRIDENT_THROW.value(), 1.2F, 0.6F);
            playSound(SoundEvents.WITHER_SHOOT, 0.4F, 1.6F);
        }
        if (shot >= ROD_EVERY * ((isAscended() ? ROD_COUNT * 2 : ROD_COUNT) - 1)) {
            rest(pause(35 + random.nextInt(20)));
        }
    }

    /** Kalahati lang ang pahinga kapag Ascended. */
    private int pause(int ticks) {
        return isAscended() ? ticks / 2 : ticks;
    }

    /** Itim na bolang iniipon sa ibabaw ng ulo saka ibinabagsak. */
    private void hurl(ServerLevel level, LivingEntity target) {
        if (target != null && time >= ORB_WINDUP) {
            Vec3 from = orb(1);
            RootBombEntity.launch(level, this, from, target.getBoundingBox().getCenter().subtract(from), 1.3, 6, 28);
            playSound(SoundEvents.WARDEN_SONIC_BOOM, 3, 0.8F);
            rest(pause(60));
        }
    }

    private Vec3 palm(LivingEntity target) {
        Vec3 forward = target.getEyePosition().subtract(getEyePosition()).normalize();
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        return getEyePosition().add(forward.scale(0.9)).add(right.scale(0.35)).subtract(0, 0.35, 0);
    }

    private void hold(ServerLevel level) {
        LivingEntity victim = hairVictim();
        if (victim == null || !victim.isAlive() || victim.level() != level || distanceTo(victim) > HAIR_RANGE + 3
                || victim instanceof Player player && (player.isCreative() || player.isSpectator()) || time > HAIR_TICKS) {
            rest(pause(45 + random.nextInt(20)));
            return;
        }
        if (time < HAIR_REACH_TICKS) {
            return;
        }
        if (time == HAIR_REACH_TICKS) {
            if (!hasLineOfSight(victim)) { // nakatago na bago umabot ang buhok
                rest(30);
                return;
            }
            playSound(SoundEvents.WOOL_PLACE, 1.5F, 0.6F);
        }
        Vec3 front = getEyePosition().add(Vec3.directionFromRotation(0, getYRot()).scale(2.2)).subtract(0, victim.getBbHeight() / 2, 0);
        Vec3 pull = front.subtract(victim.position());
        victim.setDeltaMovement(pull.normalize().scale(Math.min(0.5, pull.length() * 0.3)));
        victim.needsSync = true;
        victim.syncVelocity = true; // para makarating din sa mismong player
        victim.resetFallDistance();
        if ((time - HAIR_REACH_TICKS) % 8 == 4) {
            ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
            victim.hurtServer(level, damageSources().mobAttack(this), isAscended() ? HAIR_DAMAGE * 2.5F : HAIR_DAMAGE);
        }
        if (time == HAIR_TICKS) { // ihahagis bago bitawan
            Vec3 away = Vec3.directionFromRotation(0, getYRot());
            victim.setDeltaMovement(away.x * 1.3, 0.35, away.z * 1.3);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isBound() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && amount >= BREAK_FREE_DAMAGE * (isAscended() ? 2.5F : 1) && action() == Action.HAIR) {
            rest(60); // napabitaw
            playSound(SoundEvents.SHEEP_SHEAR, 1.5F, 0.7F);
        }
        return hurt;
    }

    // --- Boss bar at tunog ---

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
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ILLUSIONER_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 1.5F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ILLUSIONER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ILLUSIONER_DEATH;
    }
}
