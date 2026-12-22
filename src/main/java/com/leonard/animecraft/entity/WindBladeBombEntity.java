package com.leonard.animecraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * "WindBladeBomb" (konsepto: Rasen Shuriken) — throwable na bersyon ng Rasengan.
 * Habang lumilipad, umiikot siya (particle spin) at "nagtatabas" sa mga mahihinang
 * block sa dinadaanan niya (kahoy, dahon, lupa — hindi bato/ores/obsidian), tapos
 * sasabog pagkatapos ng maikling fuse, o agad kapag may tinamaan (entity o matigas
 * na block na hindi niya kayang tabasin).
 *
 * Parehong "decoupled AOE/damage/knockback" na pattern gamit sa RasenganItem at
 * SusanooArrowEntity: katamtaman lang ang EXPLOSION_POWER (block destruction/reach),
 * hiwalay na BONUS_DAMAGE at KNOCKBACK_STRENGTH ang nagbibigay ng talagang epekto.
 */
public class WindBladeBombEntity extends ThrowableItemProjectile {
    private static final float EXPLOSION_POWER = 6.0F; // 1.5x ng vanilla TNT
    private static final double DAMAGE_RADIUS = 8.0;
    private static final float BONUS_DAMAGE = 25.0F;
    private static final double KNOCKBACK_STRENGTH = 2.5;

    private static final int MAX_FUSE_TICKS = 40; // 2 segundo bago mag-auto-explode
    private static final int CUT_RADIUS = 1; // 3x3x3 na saklaw bawat tick
    private static final float MAX_CUT_HARDNESS = 2.5F; // kahoy/dahon/lupa — hindi bato/ores/obsidian

    private int fuseTicks;

    public WindBladeBombEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public WindBladeBombEntity(Level level, LivingEntity owner, ItemStack itemStack) {
        super(ModEntityTypes.WIND_BLADE_BOMB, owner, level, itemStack);
    }

    public WindBladeBombEntity(Level level, double x, double y, double z, ItemStack itemStack) {
        super(ModEntityTypes.WIND_BLADE_BOMB, x, y, z, level, itemStack);
    }

    @Override
    protected Item getDefaultItem() {
        return com.leonard.animecraft.item.ModItems.WIND_BLADE_BOMB;
    }

    @Override
    public void tick() {
        // Tabasin muna ang mahihinang blocks sa paligid BAGO mag-super.tick() — para
        // naka-clear na ang landas pagdating ng vanilla collision check, kaya
        // "nakakadaan" siya sa kahoy/dahon imbes na basta tumigil doon.
        cutPathBlocks();
        super.tick();

        if (!level().isClientSide() && level() instanceof ServerLevel serverLevel && isAlive()) {
            spinParticles(serverLevel);

            if (++fuseTicks >= MAX_FUSE_TICKS) {
                explodeAt(serverLevel, position());
            }
        }
    }

    /** Umiikot na particle trail sa paligid ng bola — ilusyon ng pag-spin nito habang lumilipad. */
    private void spinParticles(ServerLevel serverLevel) {
        double angle = (fuseTicks % 10) * (Math.PI * 2 / 10.0);
        double radius = 0.45;
        double px = getX() + Math.cos(angle) * radius;
        double pz = getZ() + Math.sin(angle) * radius;
        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, px, getY(), pz, 1, 0, 0, 0, 0.0);
        serverLevel.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 2, 0.12, 0.12, 0.12, 0.01);
    }

    /** Sinisira ang mahihinang blocks (kahoy/dahon/lupa) sa 3x3x3 paligid ng kasalukuyang puwesto. */
    private void cutPathBlocks() {
        if (level().isClientSide() || !(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos center = blockPosition();
        for (int dx = -CUT_RADIUS; dx <= CUT_RADIUS; dx++) {
            for (int dy = -CUT_RADIUS; dy <= CUT_RADIUS; dy++) {
                for (int dz = -CUT_RADIUS; dz <= CUT_RADIUS; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = serverLevel.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    float hardness = state.getDestroySpeed(serverLevel, pos);
                    if (hardness >= 0 && hardness <= MAX_CUT_HARDNESS) {
                        serverLevel.destroyBlock(pos, true);
                    }
                }
            }
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level() instanceof ServerLevel serverLevel && isAlive()) {
            explodeAt(serverLevel, hitResult.getLocation());
        }
    }

    /** Sentralisadong pagsabog — tinatawag man ito ng onHit (bumangga) o ng fuse timer. */
    private void explodeAt(ServerLevel serverLevel, Vec3 pos) {
        serverLevel.explode(getOwner(), pos.x, pos.y, pos.z, EXPLOSION_POWER, Level.ExplosionInteraction.TNT);

        AABB damageArea = new AABB(pos, pos).inflate(DAMAGE_RADIUS);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, damageArea,
                victim -> victim != getOwner() && victim.isAlive());
        DamageSource explosionDamage = serverLevel.damageSources().thrown(this, getOwner());

        for (LivingEntity victim : victims) {
            victim.hurtServer(serverLevel, explosionDamage, BONUS_DAMAGE);

            Vec3 away = victim.position().subtract(pos);
            double distance = Math.max(away.length(), 0.5);
            Vec3 direction = away.scale(1.0 / distance);
            double falloff = Math.max(0.15, 1.0 - (distance / DAMAGE_RADIUS));
            double strength = KNOCKBACK_STRENGTH * falloff;

            Vec3 push = new Vec3(
                    direction.x * strength,
                    Math.max(direction.y, 0.3) * strength,
                    direction.z * strength
            );
            victim.setDeltaMovement(victim.getDeltaMovement().add(push));
        }

        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        serverLevel.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3F, 0.9F);
        this.discard();
    }
}
