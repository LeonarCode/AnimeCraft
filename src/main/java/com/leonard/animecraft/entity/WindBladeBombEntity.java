package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.jutsu.JutsuServer;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Wind Blade Bomb (konsepto: Rasenshuriken). Diretso ang lipad at tinatabas ang malalambot na block.
 * Kapag may tinamaan (o naubos ang oras), lalaki ito at magiging bolang hangin na paulit-ulit
 * humihiwa sa lahat ng nasa loob, saka sasabog.
 */
public class WindBladeBombEntity extends ThrowableItemProjectile {
    public static final float DOME_RADIUS = 7;
    public static final int DOME_TICKS = 30;

    private static final EntityDataAccessor<Boolean> EXPANDED =
            SynchedEntityData.defineId(WindBladeBombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int MAX_FLIGHT_TICKS = 40;
    private static final double BLADE_REACH = 0.9;
    private static final int CUT_RADIUS = 1; // 3x3x3 na saklaw bawat tick
    private static final float MAX_CUT_HARDNESS = 2.5F; // kahoy/dahon/lupa — hindi bato/ores/obsidian
    private static final int HIT_EVERY = 3;
    private static final float NEEDLE_DAMAGE = 2.5F;
    private static final float EXPLOSION_POWER = 6; // 1.5x ng vanilla TNT
    private static final float FINAL_DAMAGE = 10;
    private static final double KNOCKBACK = 2.5;

    private int flightTicks;
    private int domeTicks;
    private boolean breaksBlocks = true;

    public WindBladeBombEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public WindBladeBombEntity(Level level, LivingEntity owner, ItemStack itemStack, boolean breaksBlocks) {
        super(ModEntityTypes.WIND_BLADE_BOMB, owner, level, itemStack);
        this.breaksBlocks = breaksBlocks;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.WIND_BLADE_BOMB;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EXPANDED, false);
    }

    public boolean isExpanded() {
        return entityData.get(EXPANDED);
    }

    /** Edad ng bolang hangin, para sa paglaki at paglaho nito sa client. */
    public float domeAge(float partialTick) {
        return isExpanded() ? domeTicks + partialTick : 0;
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public boolean shouldBeSaved() {
        return !isExpanded() && super.shouldBeSaved();
    }

    @Override
    public void tick() {
        if (isExpanded()) {
            baseTick();
            domeTicks++;
            if (level() instanceof ServerLevel level) {
                shred(level);
            }
            return;
        }
        if (breaksBlocks && level() instanceof ServerLevel level) {
            cutPathBlocks(level); // bago gumalaw, para malinis na ang dadaanan
        }
        super.tick();
        if (!isAlive() || isExpanded() || !(level() instanceof ServerLevel level)) {
            return;
        }
        if (flightTicks % 3 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WHIRL, SoundSource.PLAYERS, 1.2F, 1.8F);
        }
        // Malapad ang mga talim: sapat nang madaplisan ang mob.
        if (++flightTicks >= MAX_FLIGHT_TICKS || !victims(level, BLADE_REACH).isEmpty()) {
            expand(level, position());
        }
    }

    private List<LivingEntity> victims(ServerLevel level, double reach) {
        AABB area = getBoundingBox().inflate(reach);
        if (getOwner() instanceof ServerPlayer player) {
            return SwordServer.targets(player, area, victim -> true);
        }
        return level.getEntitiesOfClass(LivingEntity.class, area, victim -> victim != getOwner() && victim.isAlive());
    }

    private void cutPathBlocks(ServerLevel level) {
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-CUT_RADIUS, -CUT_RADIUS, -CUT_RADIUS),
                center.offset(CUT_RADIUS, CUT_RADIUS, CUT_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (!state.isAir() && hardness >= 0 && hardness <= MAX_CUT_HARDNESS) {
                level.destroyBlock(pos, true);
            }
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level() instanceof ServerLevel level && isAlive() && !isExpanded()) {
            expand(level, hitResult.getLocation());
        }
    }

    private void expand(ServerLevel level, Vec3 pos) {
        entityData.set(EXPANDED, true);
        setPos(pos.x, pos.y, pos.z);
        setDeltaMovement(Vec3.ZERO);
        needsSync = true;
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 3, 0.5F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 1.5F);
    }

    /** Di-mabilang na pinong talim ng hangin: maliliit pero sunod-sunod ang tama, at hinihigop papasok ang mga mob. */
    private void shred(ServerLevel level) {
        if (domeTicks > DOME_TICKS) {
            explode(level);
            return;
        }
        DamageSource source = level.damageSources().thrown(this, getOwner());
        boolean hit = domeTicks % HIT_EVERY == 0;
        for (LivingEntity victim : victims(level, DOME_RADIUS)) {
            Vec3 inward = position().subtract(victim.getBoundingBox().getCenter());
            if (inward.length() > DOME_RADIUS + victim.getBbWidth() / 2) {
                continue;
            }
            victim.setDeltaMovement(victim.getDeltaMovement().scale(0.3).add(inward.scale(0.05)));
            victim.needsSync = true;
            victim.syncVelocity = true; // para makarating din sa mismong player
            if (hit) {
                ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
                victim.hurtServer(level, source, NEEDLE_DAMAGE);
            }
        }
        if (hit) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WHIRL, SoundSource.PLAYERS, 2.5F, 1.2F + domeTicks * 0.02F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 1.8F);
        }
    }

    private void explode(ServerLevel level) {
        Vec3 pos = position();
        List<LivingEntity> victims = victims(level, DOME_RADIUS + 1);
        victims.forEach(victim -> ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0));
        level.explode(getOwner(), null, getOwner() instanceof ServerPlayer owner ? JutsuServer.sparing(owner) : null,
                pos.x, pos.y, pos.z, EXPLOSION_POWER, false,
                breaksBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        DamageSource source = level.damageSources().thrown(this, getOwner());
        for (LivingEntity victim : victims) {
            victim.hurtServer(level, source, FINAL_DAMAGE);
            Vec3 away = victim.position().subtract(pos);
            double distance = Math.max(away.length(), 0.5);
            Vec3 direction = away.scale(1 / distance);
            double strength = KNOCKBACK * Math.max(0.15, 1 - distance / (DOME_RADIUS + 1));
            victim.push(direction.x * strength, Math.max(direction.y, 0.3) * strength, direction.z * strength);
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 80, 3, 2, 3, 0.25);
        discard();
    }
}
