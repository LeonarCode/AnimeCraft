package com.leonard.animecraft.entity;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.item.SusanooEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Susanoo — higanteng espiritu sa likod ng may-ari. Hinaharang nito ang damage, humihiwa sa
 * bawat left-click, at pumapana sa right-click. Server ang may hawak ng galaw (slash o pana);
 * naka-sync ito para sabay ang animation (client/susanoo) sa totoong tama.
 */
public class SusanooEntity extends PathfinderMob {
    public enum Action {NONE, SLASH_LEFT, SLASH_RIGHT, BOW}

    public static final int DRAW_TICKS = 20; // hila ng bow bago lumipad ang palaso
    public static final int BOW_TICKS = DRAW_TICKS + 8;
    private static final int STRIKE_TICK = 3; // sabay sa pagdaan ng espada sa harap
    private static final int SLASH_TICKS = 13;

    private static final int SLASH_COOLDOWN_TICKS = 15;
    private static final int ARROW_COOLDOWN_TICKS = 60;
    private static final double LOOKUP_RADIUS = 8.0;
    private static final double BEHIND_OFFSET = 2.5; // para wala sa loob ng model ang camera
    private static final DustParticleOptions AURA = new DustParticleOptions(0x9B5CFF, 1.6F);
    // Higante ang Susanoo: kung hindi ilalayo ang third-person camera, likod lang nito ang kita.
    private static final AttributeModifier CAMERA = new AttributeModifier(
            Animecraft.id("susanoo_camera"), 8.0, AttributeModifier.Operation.ADD_VALUE);

    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(SusanooEntity.class, EntityDataSerializers.INT);
    /** Bilang ng galaw * 4 + Action, para magbago pa rin kahit ulitin ang parehong galaw. */
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(SusanooEntity.class, EntityDataSerializers.INT);

    private UUID ownerUUID;
    private LivingEntity owner;
    private int slashCooldown;
    private int arrowCooldown;
    private int actionStart;
    private boolean nextSlashRight;
    private float slashYaw;
    private float slashPitch;

    public SusanooEntity(EntityType<? extends SusanooEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 0.0);
    }

    /** Aktibong Susanoo ng player, o null. Gumagana sa server at client. */
    public static SusanooEntity of(Player player) {
        var found = player.level().getEntitiesOfClass(SusanooEntity.class,
                player.getBoundingBox().inflate(LOOKUP_RADIUS),
                susanoo -> susanoo.isAlive() && susanoo.entityData.get(OWNER_ID) == player.getId());
        return found.isEmpty() ? null : found.getFirst();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_ID, -1);
        builder.define(ACTION, 0);
    }

    public void setOwner(Player owner) {
        this.ownerUUID = owner.getUUID();
        this.owner = owner;
        entityData.set(OWNER_ID, owner.getId());
        AttributeInstance camera = owner.getAttribute(Attributes.CAMERA_DISTANCE);
        if (camera != null) {
            camera.addOrUpdateTransientModifier(CAMERA);
        }
        follow(owner);
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public Player getOwnerPlayer() {
        return level().getEntity(entityData.get(OWNER_ID)) instanceof Player player ? player : null;
    }

    public Action getAction() {
        return Action.values()[entityData.get(ACTION) & 3];
    }

    public float actionTime(float partialTick) {
        return tickCount - actionStart + partialTick;
    }

    public float slashYaw() {
        return slashYaw;
    }

    public float slashPitch() {
        return slashPitch;
    }

    private void begin(Action action) {
        entityData.set(ACTION, ((entityData.get(ACTION) >> 2) + 1) << 2 | action.ordinal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (ACTION.equals(data)) {
            actionStart = tickCount;
            Player player = getOwnerPlayer();
            if (player != null) {
                slashYaw = player.getYRot();
                slashPitch = player.getXRot();
            }
        }
    }

    /** Sisimulan ang hiwa; ang tama ay sa STRIKE_TICK. False kapag abala pa. */
    public boolean startSlash() {
        if (slashCooldown > 0 || getAction() == Action.BOW) {
            return false;
        }
        slashCooldown = SLASH_COOLDOWN_TICKS;
        begin(nextSlashRight ? Action.SLASH_RIGHT : Action.SLASH_LEFT);
        nextSlashRight = !nextSlashRight;
        level().playSound(null, getX(), getY() + 2, getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.4F, 0.5F);
        return true;
    }

    /** Sisimulan ang paghila ng bow; lilipad ang palaso pagkatapos ng DRAW_TICKS. */
    public boolean startBow() {
        if (arrowCooldown > 0 || getAction() != Action.NONE) {
            return false;
        }
        arrowCooldown = ARROW_COOLDOWN_TICKS;
        begin(Action.BOW);
        level().playSound(null, getX(), getY() + 2, getZ(),
                SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 1.6F, 0.5F);
        level().playSound(null, getX(), getY() + 2, getZ(),
                SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.PLAYERS, 0.7F, 1.3F);
        return true;
    }

    @Override
    protected void registerGoals() {
        // walang AI goals
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            Player player = getOwnerPlayer();
            if (player != null) {
                follow(player); // sa client din, para hindi nahuhuli ang higante sa may-ari
            }
            aura();
            return;
        }

        ServerPlayer player = ownerUUID != null && level() instanceof ServerLevel serverLevel
                && serverLevel.getPlayerByUUID(ownerUUID) instanceof ServerPlayer found ? found : null;
        if (player == null || !player.isAlive()) {
            this.discard();
            return;
        }
        follow(player);
        slashCooldown = Math.max(0, slashCooldown - 1);
        arrowCooldown = Math.max(0, arrowCooldown - 1);
        tickAction(player);
    }

    private void tickAction(ServerPlayer player) {
        int time = tickCount - actionStart;
        switch (getAction()) {
            case NONE -> {
            }
            case SLASH_LEFT, SLASH_RIGHT -> {
                if (time == STRIKE_TICK) {
                    SusanooEffects.strike(player, slashYaw, slashPitch);
                } else if (time >= SLASH_TICKS) {
                    begin(Action.NONE);
                }
            }
            case BOW -> {
                if (time == DRAW_TICKS) {
                    SusanooEffects.releaseArrow(player);
                } else if (time >= BOW_TICKS) {
                    begin(Action.NONE);
                }
            }
        }
    }

    /** Yaw lang ang gamit: kung kasama ang pitch, lalapit ang higante sa camera kapag tumingala. */
    private void follow(LivingEntity target) {
        Vec3 back = Vec3.directionFromRotation(0, target.getYRot()).scale(-BEHIND_OFFSET);
        this.setPos(target.getX() + back.x, target.getY(), target.getZ() + back.z);
        this.setYRot(target.getYRot());
        this.setXRot(0.0F);
        this.yBodyRot = target.getYRot();
        this.yHeadRot = target.getYRot();
    }

    private void aura() {
        for (int i = 0; i < 2; i++) {
            level().addParticle(AURA, getX() + random.nextGaussian() * 1.1,
                    getY() + random.nextDouble() * 7.5, getZ() + random.nextGaussian() * 1.1, 0, 0.06, 0);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        AttributeInstance camera = owner == null ? null : owner.getAttribute(Attributes.CAMERA_DISTANCE);
        if (camera != null) {
            camera.removeModifier(CAMERA.id());
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    getX(), getY() + getBbHeight() / 2.0, getZ(), 40, 0.5, 1.0, 0.5, 0.05);
            serverLevel.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.ENDER_DRAGON_HURT, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
        super.die(source);
    }
}
