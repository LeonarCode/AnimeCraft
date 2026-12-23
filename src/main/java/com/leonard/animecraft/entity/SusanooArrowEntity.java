package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.item.ShadowflameEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public class SusanooArrowEntity extends ThrowableItemProjectile {
    private static final float EXPLOSION_POWER = 3.0F;
    private static final float BONUS_DAMAGE = 18.0F;

    // Kapareho ng BURN_DURATION_TICKS ng ShadowflameBrandItem (5 segundo) — dahil pareho
    // namang si Amaterasu ang pinagmulan ng apoy na ito.
    private static final int AMATERASU_BURN_TICKS = 100;

    public SusanooArrowEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public SusanooArrowEntity(Level level, LivingEntity owner, ItemStack itemStack) {
        super(ModEntityTypes.SUSANOO_ARROW, owner, level, itemStack);
    }

    public SusanooArrowEntity(Level level, double x, double y, double z, ItemStack itemStack) {
        super(ModEntityTypes.SUSANOO_ARROW, x, y, z, level, itemStack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SUSANOO_ARROW_HEAD;
    }

    /** Halos diretso ang lipad, para tumama sa tinitingnan kahit malayo. */
    @Override
    protected double getDefaultGravity() {
        return 0.01;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity)
                && !(entity instanceof SusanooEntity susanoo && susanoo.getOwnerPlayer() == getOwner());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.PORTAL,
                    getX(), getY(), getZ(), 6, 0.2, 0.2, 0.2, 0.02);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    getX(), getY(), getZ(), 1, 0.1, 0.1, 0.1, 0.0);
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level() instanceof ServerLevel serverLevel) {
            double x = hitResult.getLocation().x, y = hitResult.getLocation().y, z = hitResult.getLocation().z;
            serverLevel.explode(getOwner(), x, y, z, EXPLOSION_POWER, Level.ExplosionInteraction.TNT);
            AABB damageArea = new AABB(x, y, z, x, y, z).inflate(EXPLOSION_POWER);
            List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, damageArea,
                    victim -> victim != getOwner() && victim.isAlive());
            DamageSource explosionDamage = serverLevel.damageSources().thrown(this, getOwner());
            for (LivingEntity victim : victims) {
                victim.hurtServer(serverLevel, explosionDamage, BONUS_DAMAGE);

                // Amaterasu/Shadowflame burn sa lahat ng nasabugan — parehong mekanismo
                // gamit ng ShadowflameBrandItem (kumakalat na purple Soul Fire + extra
                // damage-over-time), hindi na lang normal/ordinaryong apoy.
                if (getOwner() instanceof Player ownerPlayer) {
                    ShadowflameEffects.apply(victim, ownerPlayer, AMATERASU_BURN_TICKS);
                }
            }

            // Kahit walang natamaang kalaban (listahan ng victims ay walang laman), mag-iiwan
            // pa rin ng Amaterasu fire sa mismong lugar ng pagsabog.
            if (getOwner() instanceof Player ownerPlayer) {
                ShadowflameEffects.igniteArea(serverLevel, BlockPos.containing(hitResult.getLocation()),
                        ownerPlayer, AMATERASU_BURN_TICKS);
            }

            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0, 0, 0, 0);
            this.discard();
        }
    }
}
