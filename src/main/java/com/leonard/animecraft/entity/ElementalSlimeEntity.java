package com.leonard.animecraft.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Slime na may elemento: talon, laki at paghahati ng vanilla slime, pero may dagdag na epekto ang bawat tama.
 * Bawat elemento ay sariling entity type, kaya kusang kapareho ng elemento ang mga nahahati.
 */
public class ElementalSlimeEntity extends Slime {
    private static final double ARC_RANGE = 4;

    private final MagicElement element;

    public ElementalSlimeEntity(EntityType<? extends ElementalSlimeEntity> type, Level level, MagicElement element) {
        super(type, level);
        this.element = element;
    }

    public static AttributeSupplier.Builder createAttributes(MagicElement element) {
        AttributeSupplier.Builder attributes = Monster.createMonsterAttributes();
        return element == MagicElement.WATER ? attributes.add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1) : attributes;
    }

    public MagicElement element() {
        return element;
    }

    @Override
    public void setSize(int size, boolean heal) {
        super.setSize(size, heal);
        if (element == MagicElement.EARTH) { // matibay at mabigat ang tama, pero mabagal
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(getSize() + 2);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * 0.65);
        }
    }

    @Override
    protected void setCubeMobHealth(int size) {
        super.setCubeMobHealth(size);
        if (element == MagicElement.EARTH) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(size * size * 1.5);
        }
    }

    @Override
    protected float getJumpPower() {
        return super.getJumpPower() * (element == MagicElement.WIND ? 1.5F : 1);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return element.particle();
    }

    /** Epekto lang kapag talagang nabawasan ang buhay: hindi kapag nasalag o kaka-tama lang. */
    @Override
    protected void dealDamage(LivingEntity victim) {
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        super.dealDamage(victim);
        if (level() instanceof ServerLevel level && victim.getHealth() + victim.getAbsorptionAmount() < before) {
            affect(level, victim);
        }
    }

    private void affect(ServerLevel level, LivingEntity victim) {
        Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
        switch (element) {
            case FIRE -> victim.igniteForSeconds(3);
            case ICE -> {
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this);
                if (victim.canFreeze()) {
                    victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 200));
                }
            }
            case WIND -> MagicSpellEntity.launch(victim, away.scale(0.5).add(0, 0.5, 0));
            case WATER -> {
                victim.clearFire();
                MagicSpellEntity.launch(victim, away.scale(0.8).add(0, 0.1, 0));
            }
            case EARTH -> { // nasa damage na ang bigat nito
            }
            case LIGHTNING -> arc(level, victim);
        }
        level.sendParticles(element.particle(), victim.getX(), victim.getY(0.5), victim.getZ(), 12, 0.3, 0.4, 0.3, 0.05);
    }

    /** Tatalon ang kidlat sa pinakamalapit na katabi ng tinamaan; hindi sa mga kapwa halimaw. */
    private void arc(ServerLevel level, LivingEntity victim) {
        level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(ARC_RANGE),
                        other -> other != victim && !(other instanceof Enemy) && other.isAlive() && !other.isSpectator()
                                && canAttack(other) && victim.hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(victim::distanceToSqr)).ifPresent(next -> {
                    Vec3 from = victim.getBoundingBox().getCenter();
                    Vec3 path = next.getBoundingBox().getCenter().subtract(from);
                    for (double step = 0; step <= 1; step += 0.08) {
                        Vec3 at = from.add(path.scale(step));
                        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 2, 0.08, 0.08, 0.08, 0);
                    }
                    next.hurtServer(level, damageSources().mobAttack(this), getAttackDamage());
                    next.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4F, 1.8F);
                });
    }
}
