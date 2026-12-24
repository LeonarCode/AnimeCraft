package com.leonard.animecraft.entity.dragon;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Mga tinatawag ng dragon: ipo-ipo, batong tulis, bumabagsak na yelo, kulungang yelo at kidlat. */
public class DragonHazardEntity extends Entity {
    public enum Kind {
        TORNADO(110, 0), SPIKE(40, 3), ICICLE(34, 16), PRISON(50, 0), STRIKE(22, 14);

        /** Kabuuang tagal, at kung kailan tatama; parehong binibilang matapos ang delay. */
        public final int life;
        public final int impact;

        Kind(int life, int impact) {
            this.life = life;
            this.impact = impact;
        }
    }

    public static final double TORNADO_RADIUS = 3;
    public static final double TORNADO_HEIGHT = 10;
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(DragonHazardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DELAY =
            SynchedEntityData.defineId(DragonHazardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(DragonHazardEntity.class, EntityDataSerializers.FLOAT);

    private ElementalDragonEntity dragon;
    private LivingEntity target;

    public DragonHazardEntity(EntityType<? extends DragonHazardEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static DragonHazardEntity spawn(ServerLevel level, ElementalDragonEntity dragon, Kind kind, Vec3 at, LivingEntity target) {
        DragonHazardEntity hazard = new DragonHazardEntity(ModEntityTypes.DRAGON_HAZARD, level);
        hazard.dragon = dragon;
        hazard.target = target;
        hazard.entityData.set(KIND, kind.ordinal());
        hazard.entityData.set(SIZE, target == null ? 1 : target.getBbHeight());
        hazard.setPos(at);
        level.addFreshEntity(hazard);
        return hazard;
    }

    void delay(int ticks) {
        entityData.set(DELAY, ticks);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(DELAY, 0);
        builder.define(SIZE, 1F);
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public float size() {
        return entityData.get(SIZE);
    }

    /** Edad matapos ang delay; negatibo kapag hindi pa lumilitaw. */
    public float age(float partialTick) {
        return tickCount + partialTick - entityData.get(DELAY);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        int age = (int) age(0);
        if (dragon == null || dragon.isRemoved() || age > kind().life) {
            discard();
            return;
        }
        switch (kind()) {
            case TORNADO -> whirl(level, age);
            case PRISON -> hold(level, age);
            case SPIKE -> {
                if (age == 1) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stateBelow()), getX(), getY() + 0.2, getZ(), 14, 0.4, 0.2, 0.4, 0.1);
                    sound(level, SoundEvents.DRIPSTONE_BLOCK_BREAK, 1.2F, 0.6F);
                } else if (age == kind().impact) {
                    for (LivingEntity victim : prey(level, 1.1, 2.6)) {
                        if (hurt(level, victim, 8)) {
                            ElementalDragonEntity.fling(victim, new Vec3(0, 0.7, 0));
                        }
                    }
                }
            }
            case ICICLE -> {
                if (age == kind().impact) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()),
                            getX(), getY() + 0.4, getZ(), 30, 0.5, 0.4, 0.5, 0.15);
                    sound(level, SoundEvents.GLASS_BREAK, 1.3F, 0.7F);
                    for (LivingEntity victim : prey(level, 1.4, 2)) {
                        if (hurt(level, victim, 6)) {
                            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), dragon);
                        }
                    }
                }
            }
            case STRIKE -> {
                if (age < kind().impact) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.3, getZ(), 6, 0.7, 0.3, 0.7, 0.1);
                } else if (age == kind().impact) {
                    LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
                    bolt.setPos(position());
                    bolt.setVisualOnly(true); // walang sunog sa paligid
                    level.addFreshEntity(bolt);
                    for (LivingEntity victim : prey(level, 2, 3)) {
                        hurt(level, victim, 9);
                    }
                }
            }
        }
    }

    private net.minecraft.world.level.block.state.BlockState stateBelow() {
        net.minecraft.world.level.block.state.BlockState state = level().getBlockState(BlockPos.containing(position().subtract(0, 0.2, 0)));
        return state.isAir() ? Blocks.STONE.defaultBlockState() : state;
    }

    /** Hinahabol ang target nang mas mabagal sa takbo; iniikot at inaangat ang mahuli. */
    private void whirl(ServerLevel level, int age) {
        if (target != null && target.isAlive()) {
            Vec3 path = target.position().subtract(position()).multiply(1, 0, 1);
            if (path.length() > 0.3) {
                Vec3 next = position().add(path.normalize().scale(0.22));
                Vec3 ground = dragon.ground(next);
                setPos(next.x, ground == null ? next.y : getY() + Math.clamp(ground.y - getY(), -0.5, 0.5), next.z);
            }
        }
        if (age % 10 == 0) {
            sound(level, SoundEvents.BREEZE_WHIRL, 2, 0.6F);
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stateBelow()), getX(), getY() + 0.3, getZ(), 5, 1, 0.2, 1, 0.2);
        for (LivingEntity victim : prey(level, TORNADO_RADIUS, TORNADO_HEIGHT)) {
            Vec3 in = position().subtract(victim.position()).multiply(1, 0, 1);
            Vec3 around = new Vec3(-in.z, 0, in.x).normalize().scale(0.42);
            double height = victim.getY() - getY();
            if (age >= kind().life - 1 || height > TORNADO_HEIGHT * 0.75) {
                ElementalDragonEntity.fling(victim, around.scale(2.6).add(0, 0.35, 0)); // ihahagis palabas
            } else {
                ElementalDragonEntity.fling(victim, around.add(in.scale(0.12)).add(0, 0.24, 0));
                victim.resetFallDistance();
            }
            if (age % 15 == 0) {
                hurt(level, victim, 3);
            }
        }
    }

    private void hold(ServerLevel level, int age) {
        if (target == null || !target.isAlive() || target.level() != level) {
            discard();
            return;
        }
        if (age == 1) {
            sound(level, SoundEvents.GLASS_PLACE, 2, 0.5F);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, kind().life, 9), dragon);
        }
        setPos(target.position());
        if (age < kind().life) {
            ElementalDragonEntity.fling(target, new Vec3(0, Math.min(0, target.getDeltaMovement().y), 0));
        } else {
            sound(level, SoundEvents.GLASS_BREAK, 2, 0.6F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                    getX(), getY() + size() / 2, getZ(), 60, 0.6, size() / 2, 0.6, 0.2);
        }
    }

    private java.util.List<LivingEntity> prey(ServerLevel level, double radius, double height) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position().add(0, height, 0)).inflate(radius, 0.3, radius),
                entity -> dragon.isPrey(entity)
                        && entity.position().subtract(position()).horizontalDistance() < radius + entity.getBbWidth() / 2);
    }

    private boolean hurt(ServerLevel level, LivingEntity victim, float damage) {
        ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
        return victim.hurtServer(level, damageSources().mobAttack(dragon), damage);
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), sound, SoundSource.NEUTRAL, volume, pitch);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
