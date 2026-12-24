package com.leonard.animecraft.entity.dragon;

import com.leonard.animecraft.entity.GuildMageEntity;
import com.leonard.animecraft.gear.GearServer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Neutral na dragon: payapa hanggang saktan, at napapaamo sa paboritong pagkain ng elemento nito.
 * Dito ang pag-aamo, pagpili ng atake at buga; ang galaw at mga atake ay nasa bawat uri.
 */
public abstract class ElementalDragonEntity extends TamableAnimal {
    /** BREATH = buga mula sa bibig, RUSH = sugod ng katawan, SUMMON = tawag sa elemento. */
    public enum Attack {NONE, BREATH, RUSH, SUMMON}

    /** Tagal ng pag-iipon bago ang bawat atake, para makaiwas ang kalaban. */
    public static final int WINDUP = 16;
    /** Bilang ng nakaraang tick na tinatandaan para sumunod ang mahabang katawan sa dinaanan ng ulo. */
    public static final int HISTORY = 64;
    private static final int TAME_CHANCE = 5;
    private static final float FOOD_HEAL = 20;
    private static final double LOSE_TARGET = 48;

    private static final EntityDataAccessor<Integer> ATTACK =
            SynchedEntityData.defineId(ElementalDragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3fc> AIM =
            SynchedEntityData.defineId(ElementalDragonEntity.class, EntityDataSerializers.VECTOR3);

    public final DragonElement element;
    protected int attackTime;
    protected int cooldown = 30;
    private Attack previous = Attack.NONE;
    private GuildMageEntity caller;
    private int calledAt;
    private int rideTime;
    /** Entity at punto na tinitingnan ng nakasakay habang umaatake. */
    private LivingEntity marked;
    private ArmorStand spot;

    // Para lang sa itsura sa client.
    private final float[] yaws = new float[HISTORY];
    private final float[] pitches = new float[HISTORY];
    private final Vec3[] trail = new Vec3[14];
    private boolean remembered;
    private Vec3 aim = Vec3.ZERO;
    private Vec3 previousAim = Vec3.ZERO;
    private float pitch;
    private float previousPitch;
    private float carry;
    private float previousCarry;
    private float roll;
    private float previousRoll;
    private float rest;
    private float previousRest;

    protected ElementalDragonEntity(EntityType<? extends ElementalDragonEntity> type, Level level, DragonElement element) {
        super(type, level);
        this.element = element;
        xpReward = 40;
    }

    protected static AttributeSupplier.Builder attributes(double health, double armor) {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ARMOR, armor)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.CAMERA_DISTANCE, 12.0) // buong dragon ang kita sa F5 habang nakasakay
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    /** Bihira, nasa ilalim ng langit, at isa lang sa malawak na lugar. */
    public static boolean canSpawn(EntityType<? extends ElementalDragonEntity> type, ServerLevelAccessor level,
                                   EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return rare(level, reason, pos, random, 8) && level.canSeeSky(pos);
    }

    protected static boolean rare(ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random, int chance) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
            return true;
        }
        return random.nextInt(chance) == 0 && (!(level instanceof ServerLevel world)
                || world.getEntitiesOfClass(ElementalDragonEntity.class, new AABB(pos).inflate(160)).isEmpty());
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0; // hindi lang sa damo lumalabas
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTACK, 0);
        builder.define(AIM, new Vector3f());
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    // --- Pag-aamo ---

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(element.food);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            if (isTame() ? getHealth() >= getMaxHealth() : getTarget() != null) {
                return InteractionResult.PASS; // busog na, o galit pa
            }
            if (level() instanceof ServerLevel level) {
                stack.consume(1, player);
                heal(FOOD_HEAL);
                playSound(SoundEvents.HORSE_EAT, 1.5F, 0.6F);
                if (!isTame()) {
                    boolean tamed = random.nextInt(TAME_CHANCE) == 0;
                    if (tamed) {
                        tame(player);
                        roar(1);
                    }
                    level.broadcastEntityEvent(this, (byte) (tamed ? 7 : 6)); // puso o usok
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (isOwnedBy(player) && hand == InteractionHand.MAIN_HAND && stack.isEmpty() && !isVehicle()) {
            if (!level().isClientSide()) {
                setTarget(null);
                if (player.isSecondaryUseActive()) {
                    setOrderedToSit(!isOrderedToSit());
                } else {
                    setOrderedToSit(false);
                    setInSittingPose(false);
                    player.startRiding(this);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !(owner instanceof Player player) || !GearServer.isOwn(player, target)
                && !(target instanceof Player other && !player.canHarmPlayer(other));
    }

    /** Tinatamaan lang ang kaaway: hindi ang may-ari, mga alaga niya, hayop o nakikinood. */
    public boolean isPrey(LivingEntity entity) {
        if (entity == this || hasPassenger(entity) || !entity.isAlive() || entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        LivingEntity owner = getOwner();
        if (entity == owner || owner instanceof Player player && GearServer.isOwn(player, entity)) {
            return false;
        }
        return entity == getTarget() || entity == marked || entity instanceof Enemy;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public boolean canMate(Animal partner) {
        return false;
    }

    /** Tinatawag ng mage na gustong magpaamo; kailangang ulitin bawat tick. */
    public void call(GuildMageEntity mage) {
        caller = mage;
        calledAt = tickCount;
    }

    public GuildMageEntity caller() {
        return caller != null && caller.isAlive() && tickCount - calledAt < 10 ? caller : null;
    }

    /** Napaamo ng mage: siya na ang amo, at nakasakay agad. */
    public void bond(GuildMageEntity mage) {
        setTame(true, true);
        setOwner(mage);
        setOrderedToSit(false);
        setTarget(null);
        caller = null;
        mage.startRiding(this);
        roar(1);
        level().broadcastEntityEvent(this, (byte) 7);
    }

    /** Ligaw ulit kapag namatay ang amo nitong mage. */
    public void release() {
        ejectPassengers();
        setTame(false, true);
        setOwnerReference(null);
        setTarget(null);
    }

    /** Pinakamalapit na player na may hawak ng paboritong pagkain, o ang mage na tumatawag dito. */
    protected LivingEntity tempter() {
        if (caller() != null) {
            return caller;
        }
        if (getOwner() instanceof GuildMageEntity) {
            return null;
        }
        return level().getNearestPlayer(getX(), getY(), getZ(), 24, entity -> entity instanceof Player player
                && !player.isSpectator() && (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem())));
    }

    // --- Pagsakay ---

    /** Upuan mula sa paa ng dragon: x = pasulong, y = pataas, sa blocks. */
    protected abstract Vec3 seat();

    /** Hindi masasakal ang sakay kapag sumayad sa kisame, at hindi kailanman malulunod sa sakay ng Water. */
    public static void initialize() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity.getVehicle() instanceof ElementalDragonEntity dragon && (source.is(DamageTypes.IN_WALL)
                        || source.is(DamageTypes.DROWN) && dragon.element == DragonElement.WATER)));
    }

    /** May-aring player na nakasakay; null kapag mage o walang sakay. */
    public Player rider() {
        return getFirstPassenger() instanceof Player player && isOwnedBy(player) ? player : null;
    }

    /** Sa sugod, ang atake ang nagmamaneho; sa ibang oras ay ang player. Ang mage ay hindi nagmamaneho. */
    @Override
    public LivingEntity getControllingPassenger() {
        return attack() == Attack.RUSH ? null : rider();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // Sumasabay sa pagyuko ng katawan ng lumilipad (0.7 rin ang gamit ng modelo).
        float tilt = pitch * 0.7F * (1 - rest) * Mth.DEG_TO_RAD;
        Vec3 seat = seat();
        double up = seat.y - 1.9;
        return new Vec3(0, 1.9 + up * Mth.cos(tilt) - seat.x * Mth.sin(tilt), seat.x * Mth.cos(tilt) + up * Mth.sin(tilt))
                .yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        breathe(passenger);
    }

    /** Humihinga sa ilalim ng tubig ang sakay ng Water; tumatagal pa nang kaunti pagbaba. */
    private void breathe(Entity passenger) {
        if (element == DragonElement.WATER && !level().isClientSide() && passenger instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0, true, false));
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide() || !(passenger instanceof LivingEntity living) || living.isRemoved()) {
            return;
        }
        marked = null;
        rideTime = 0;
        if (living instanceof Player && attack() != Attack.NONE) {
            finish(20);
        }
        if (!onGround() && !isInWater()) { // hindi mahuhulog nang mabilis ang tumalon mula sa langit
            living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400));
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(rider.xxa, rider.isJumping() ? 1 : 0, rider.zza);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setYRot(Mth.approachDegrees(getYRot(), rider.getYRot(), 9)); // mabigat ang katawan, hindi biglang lilingon
        setXRot(rider.getXRot() * 0.5F);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Hinihinging direksiyon ng nakasakay: pasulong ayon sa tingin, patagilid, at pataas sa Space. */
    protected static Vec3 steering(Player rider, Vec3 input) {
        Vec3 front = Vec3.directionFromRotation(0, rider.getYRot());
        return rider.getLookAngle().scale(input.z > 0 ? 1 : input.z < 0 ? -0.35 : 0)
                .add(new Vec3(front.z, 0, -front.x).scale(input.x * 0.5)).add(0, input.y * 0.6, 0);
    }

    protected boolean canCommand(Attack attack) {
        return true;
    }

    /** Utos ng nakasakay: 0 = unang atake, 1 = ikalawa. False kapag hindi pa handa. */
    public boolean command(Player player, int slot) {
        if (rider() != player || !isAlive() || attack() != Attack.NONE || cooldown > 0) {
            return false;
        }
        Attack attack = attacks().get(Mth.clamp(slot, 0, attacks().size() - 1));
        if (!canCommand(attack)) {
            return false;
        }
        marked = null;
        look(player);
        start(attack);
        return true;
    }

    /** Hinahanap ang tinitingnan ng nakasakay: ang entity, o ang mismong punto. */
    private void look(Player rider) {
        Vec3 eye = rider.getEyePosition();
        Vec3 look = rider.getLookAngle();
        Vec3 end = level().clip(new ClipContext(eye, eye.add(look.scale(LOSE_TARGET)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getLocation();
        LivingEntity seen = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), entity ->
                entity != this && !hasPassenger(entity) && entity.isAlive() && !entity.isSpectator() && wantsToAttack(entity, rider))) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.6).clip(eye, end);
            if (hit.isPresent() && hit.get().distanceToSqr(eye) < nearest) {
                nearest = hit.get().distanceToSqr(eye);
                seen = entity;
            }
        }
        if (seen != null) {
            marked = seen;
        }
        Vec3 point = seen != null ? seen.getBoundingBox().getCenter() : end;
        if (point.distanceTo(eye) < 9) { // laging nasa harap ng bibig
            point = eye.add(look.scale(9));
        }
        if (point.y < level().getMinY()) {
            point = new Vec3(point.x, level().getMinY(), point.z);
        }
        if (spot == null || spot.level() != level()) {
            spot = new ArmorStand(level(), 0, 0, 0); // hindi inilalagay sa mundo; pananda lang ng tinitingnan
        }
        spot.setPos(point.subtract(0, spot.getBbHeight() / 2, 0));
    }

    /** Pinupuntirya: ang target nito, o ang tinitingnan ng nakasakay. */
    private LivingEntity quarry() {
        if (rider() == null) {
            return getTarget();
        }
        return attack() == Attack.RUSH && marked != null && marked.isAlive() ? marked : spot;
    }

    /** Bawat tick na may nakasakay na may-ari; hindi tumatakbo rito ang sariling isip ng dragon. */
    private void ridden(ServerLevel level, Player rider) {
        setTarget(null);
        getNavigation().stop();
        if (++rideTime == 45 && rider instanceof ServerPlayer player) { // pagkatapos ng sariling paalala ng Minecraft
            player.sendOverlayMessage(Component.translatable("message.animecraft.dragon_ride"));
        }
        if (tickCount % 22 == 0 && isFlyingVehicle() && !onGround()) {
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.9F, element.voice);
        }
        if (attack() == Attack.NONE) {
            cooldown -= 2; // mas madalas umatake kapag inuutusan
            return;
        }
        look(rider);
        perform(level, attack(), quarry(), attackTime);
    }

    /** Iisa ang kalaban ng mage at ng dragon niya. */
    private void share(GuildMageEntity mage) {
        if (!hasPassenger(mage)) {
            return;
        }
        LivingEntity target = getTarget();
        LivingEntity other = mage.getTarget();
        if (target == null && other != null && other.isAlive() && distanceTo(other) < LOSE_TARGET - 8) {
            setTarget(other);
        } else if (other == null && target != null && target.isAlive()) {
            mage.setTarget(target);
        }
    }

    // --- Atake ---

    public Attack attack() {
        return Attack.values()[entityData.get(ATTACK)];
    }

    protected abstract List<Attack> attacks();

    protected boolean canStart(Attack attack, LivingEntity target) {
        return distanceTo(target) < (attack == Attack.BREATH ? element.breathRange : 26);
    }

    /** Bawat tick ng atake; tinatapos ito ng {@link #finish}. */
    protected abstract void perform(ServerLevel level, Attack attack, LivingEntity target, int time);

    protected abstract void steer(ServerLevel level, LivingEntity target);

    public void start(Attack attack) {
        attackTime = 0;
        previous = attack;
        entityData.set(ATTACK, attack.ordinal());
        LivingEntity target = quarry();
        if (target != null) {
            aimAt(target, 1);
        }
        roar(attack == Attack.BREATH ? 1.2F : 0.9F);
    }

    protected void finish(int rest) {
        entityData.set(ATTACK, 0);
        attackTime = 0;
        cooldown = rest + random.nextInt(20);
    }

    protected void roar(float pitch) {
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.6F, element.voice * pitch);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        setInSittingPose(isOrderedToSit());
        if (rider() != null) {
            return; // nasa ridden
        }
        if (getOwner() instanceof GuildMageEntity mage) {
            share(mage);
        }
        LivingEntity target = getTarget();
        LivingEntity owner = getOwner();
        if (target != null && (!target.isAlive() || isOrderedToSit() || distanceTo(target) > LOSE_TARGET
                || owner != null && distanceTo(owner) > LOSE_TARGET)) {
            setTarget(null);
            target = null;
        }
        steer(level, target);
        Attack attack = attack();
        if (attack != Attack.NONE) {
            if (target == null) {
                finish(20);
            } else {
                perform(level, attack, target, attackTime);
            }
        } else if (target != null && --cooldown <= 0 && getSensing().hasLineOfSight(target)) {
            List<Attack> ready = new ArrayList<>();
            for (Attack option : attacks()) {
                if (canStart(option, target)) {
                    ready.add(option);
                }
            }
            if (ready.size() > 1) {
                ready.remove(previous); // salit-salitan
            }
            if (!ready.isEmpty()) {
                start(ready.get(random.nextInt(ready.size())));
            }
        }
    }

    protected boolean strike(ServerLevel level, LivingEntity victim, float damage) {
        return victim.hurtServer(level, damageSources().mobAttack(this), damage);
    }

    /** Hagis na umaabot din sa sariling client ng player. */
    public static void fling(LivingEntity victim, Vec3 speed) {
        victim.setDeltaMovement(speed);
        victim.needsSync = true;
        victim.syncVelocity = true;
    }

    protected List<LivingEntity> preyIn(AABB box) {
        return level().getEntitiesOfClass(LivingEntity.class, box, this::isPrey);
    }

    protected void aimAt(LivingEntity target, double follow) {
        Vec3 goal = target.getBoundingBox().getCenter();
        if (!clear(goal) && clear(target.getEyePosition())) { // natatakpan ang katawan pero kita ang ulo
            goal = target.getEyePosition();
        }
        aim = attackTime == 0 ? goal : aim.lerp(goal, rider() != null ? 0.6 : follow);
        entityData.set(AIM, aim.toVector3f());
    }

    /** Walang harang mula sa bibig hanggang sa puntong ito. */
    private boolean clear(Vec3 point) {
        return level().clip(new ClipContext(mouth(1), point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    /** Direksiyon ng buga; mas mabagal humabol kaysa takbo ng player kaya naiiwasan. */
    protected Vec3 breathLine() {
        return aim.subtract(mouth(1)).normalize();
    }

    /** Tinatamaan ang lahat ng kaaway sa loob ng buga na hindi natatakpan ng pader. */
    protected void breathe(ServerLevel level, LivingEntity target, float damage, Consumer<LivingEntity> effect) {
        aimAt(target, 0.18);
        if (attackTime < WINDUP) {
            return;
        }
        Vec3 mouth = mouth(1);
        Vec3 line = breathLine();
        for (LivingEntity victim : preyIn(new AABB(mouth, mouth.add(line.scale(element.breathRange))).inflate(4))) {
            Vec3 offset = victim.getBoundingBox().getCenter().subtract(mouth);
            double along = offset.dot(line);
            double away = offset.subtract(line.scale(along)).length();
            if (along > -1 && along < element.breathRange
                    && (clear(victim.getBoundingBox().getCenter()) || clear(victim.getEyePosition()))
                    && away < 0.6 + along * element.breathSpread + victim.getBbWidth() / 2) {
                if (attackTime % 10 == 0) {
                    strike(level, victim, damage);
                }
                effect.accept(victim);
            }
        }
    }

    /** Kumpol ng particle na sumasama sa buga. */
    protected void spray(ServerLevel level, ParticleOptions particle, int count) {
        Vec3 mouth = mouth(1);
        Vec3 line = breathLine();
        for (int i = 0; i < count; i++) {
            double along = random.nextDouble() * element.breathRange * 0.9;
            Vec3 at = mouth.add(line.scale(along));
            double spread = 0.2 + along * element.breathSpread * 0.6;
            level.sendParticles(particle, at.x, at.y, at.z, 1, spread, spread, spread, 0.02);
        }
    }

    protected void burst(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    // --- Posisyon ng katawan ---

    /** Layo ng bibig mula sa paa: x = pasulong, y = pataas, sa blocks. */
    protected abstract Vec3 mouthOffset();

    public Vec3 facing(float partialTick) {
        return Vec3.directionFromRotation(0, Mth.rotLerp(partialTick, yBodyRotO, yBodyRot));
    }

    /** Galaw ng bibig kapag nakababa ang leeg para makakita ang nakasakay. */
    protected Vec3 riddenMouth() {
        return Vec3.ZERO;
    }

    /** 0 hanggang 1: pagbaba ng leeg kapag may sakay. */
    public float carry(float partialTick) {
        return Mth.lerp(partialTick, previousCarry, carry);
    }

    public Vec3 mouth(float partialTick) {
        Vec3 offset = mouthOffset().add(riddenMouth().scale(carry(partialTick)));
        return getPosition(partialTick).add(facing(partialTick).scale(offset.x)).add(0, offset.y, 0);
    }

    /** Harap ng lupa sa ilalim ng puwesto; null kapag walang lupa. */
    protected Vec3 ground(Vec3 spot) {
        HitResult hit = level().clip(new ClipContext(spot.add(0, 2, 0), spot.subtract(0, 48, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    protected void turnTo(Vec3 direction, float speed) {
        if (direction.horizontalDistanceSqr() > 1.0E-4) {
            setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-direction.x, direction.z)), speed));
            yBodyRot = getYRot();
        }
    }

    // --- Itsura sa client ---

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && isAlive()) {
            Player rider = rider();
            if (rider != null) {
                ridden(level, rider);
            }
            if (tickCount % 20 == 0) {
                getPassengers().forEach(this::breathe);
            }
        }
        previousCarry = carry;
        carry = Mth.clamp(carry + (isVehicle() ? 0.08F : -0.08F), 0, 1);
        if (attack() != Attack.NONE) {
            attackTime++;
        }
        if (level().isClientSide()) {
            look();
        }
    }

    private void look() {
        previousAim = aim;
        aim = aim.lerp(new Vec3(entityData.get(AIM)), attackTime <= 1 ? 1 : 0.4);
        Vec3 moved = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        previousPitch = pitch;
        float wanted = moved.length() < 0.04 ? 0 : (float) -Math.toDegrees(Math.atan2(moved.y, moved.horizontalDistance() + 0.05));
        pitch = Mth.lerp(0.2F, pitch, wanted);
        previousRoll = roll;
        roll = Mth.lerp(0.15F, roll, Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO) * 6, -40, 40));
        previousRest = rest;
        rest = Mth.clamp(rest + (onGround() && attack() == Attack.NONE ? 0.08F : -0.12F), 0, 1);
        if (!remembered) {
            remembered = true;
            java.util.Arrays.fill(yaws, yBodyRot);
            java.util.Arrays.fill(trail, position());
        }
        System.arraycopy(yaws, 0, yaws, 1, HISTORY - 1);
        System.arraycopy(pitches, 0, pitches, 1, HISTORY - 1);
        System.arraycopy(trail, 0, trail, 1, trail.length - 1);
        trail[0] = position();
        yaws[0] = yBodyRot;
        pitches[0] = pitch;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (ATTACK.equals(accessor) && level().isClientSide()) {
            attackTime = 0;
        }
    }

    public float attackTime(float partialTick) {
        return attack() == Attack.NONE ? 0 : attackTime + partialTick;
    }

    public Vec3 aim(float partialTick) {
        return previousAim.lerp(aim, partialTick);
    }

    public float pitch(float partialTick) {
        return Mth.lerp(partialTick, previousPitch, pitch);
    }

    public float roll(float partialTick) {
        return Mth.lerp(partialTick, previousRoll, roll);
    }

    /** 1 kapag nakalapag at nakatiklop ang pakpak. */
    public float rest(float partialTick) {
        return Mth.lerp(partialTick, previousRest, rest);
    }

    /** Mga dinaanan nitong nakaraang tick, para sa bakas ng kidlat. */
    public List<Vec3> trail() {
        return trail[0] == null ? List.of() : List.of(trail);
    }

    /** Harap ng ulo ilang tick na ang nakaraan, kaugnay ng ngayon. */
    public float pastYaw(float ticks) {
        return past(yaws, ticks);
    }

    public float pastPitch(float ticks) {
        return past(pitches, ticks);
    }

    private static float past(float[] values, float ticks) {
        int index = Mth.clamp((int) ticks, 0, HISTORY - 2);
        return Mth.rotLerp(Mth.clamp(ticks - index, 0, 1), values[index], values[index + 1]);
    }

    // --- Tunog ---

    @Override
    public float getVoicePitch() {
        return element.voice * (0.9F + random.nextFloat() * 0.2F);
    }

    @Override
    protected float getSoundVolume() {
        return 1.5F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENDER_DRAGON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    protected static final ParticleOptions SMOKE = ParticleTypes.LARGE_SMOKE;
}
