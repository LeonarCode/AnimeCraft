package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Ang mismong inihahagis na bola ng Spirit Bomb — lumilipad papunta sa tinitingnan ng
 * caster, may berdeng particle trail, tapos sumasabog pagdating sa unang tinamaan.
 *
 * MAHALAGA: ang block-destruction ay HINDI na ginagawa lahat sa isang tick (dati, sa
 * malalaking radius, nagiging libo-libong block operations sa IISANG tick — ito yung
 * nagdudulot ng matagal na freeze/lag na parang "walang nangyari"). Ngayon, pagkatapos
 * ng hit, inilalagay muna sa isang queue ang lahat ng block positions, tapos pinopoproseso
 * lamang ng BLOCKS_PER_TICK bawat tick hanggang maubos — kaya kahit gaano pa ito kalaki,
 * hindi na dapat magfreeze, "lumalaki" lang nang paunti-unti ang crater sa loob ng
 * ilang segundo (mas parang totoong chain-reaction na pagsabog pa nga, hindi biglaan).
 */
public class SpiritBombEntity extends ThrowableItemProjectile {
    private static final DustParticleOptions SPIRIT_GREEN = new DustParticleOptions(0x7CFC00, 3.5F);

    private static final float FLAVOR_EXPLOSION_POWER = 12.0F; // 3x TNT, visual/boom lang
    private static final int DESTROY_RADIUS = 20; // balik na sa "godlike" na kalakihan
    private static final int BLOCKS_PER_TICK = 600; // kontrolado kahit malaki ang radius
    private static final double DAMAGE_RADIUS = 40.0;
    private static final float BONUS_DAMAGE = 1000.0F;
    private static final double KNOCKBACK_STRENGTH = 10.0;
    // Walang "isRaining" setter sa version na ito — purely visual-level lang ang
    // weather, kaya may "background weather cycle" na patuloy na humihila pabalik ang
    // antas kahit matapos nating i-zero ito. Solusyon: pareho sa ginawa nating
    // "force every tick" habang nagcha-charge, ganito rin gagawin pero sa paglinaw —
    // ipagpapatuloy ang pag-zero bawat tick sa loob ng WEATHER_CLEAR_TICKS matapos
    // sumabog, para talagang manatiling malinaw (hindi lang isang sandali).
    private static final int WEATHER_CLEAR_TICKS = 600; // 30 segundong tiyak na malinaw

    private final Deque<BlockPos> pendingBlocks = new ArrayDeque<>();
    private boolean detonating = false;
    private int weatherClearTicksLeft = 0;

    public SpiritBombEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public SpiritBombEntity(Level level, LivingEntity owner, ItemStack itemStack) {
        super(ModEntityTypes.SPIRIT_BOMB, owner, level, itemStack);
    }

    public SpiritBombEntity(Level level, double x, double y, double z, ItemStack itemStack) {
        super(ModEntityTypes.SPIRIT_BOMB, x, y, z, level, itemStack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SPIRIT_BOMB;
    }

    @Override
    public void tick() {
        if (detonating) {
            processPendingBlocks();
            return;
        }

        super.tick();
        if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(SPIRIT_GREEN, getX(), getY(), getZ(), 6, 0.3, 0.3, 0.3, 0.02);
            serverLevel.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 1, 0.1, 0.1, 0.1, 0.0);
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!detonating && level() instanceof ServerLevel serverLevel) {
            beginDetonation(serverLevel, hitResult.getLocation());
        }
    }

    /** Agad na nangyayari pagtama: flavor explosion, damage/knockback, particles, sound. */
    private void beginDetonation(ServerLevel serverLevel, Vec3 center) {
        detonating = true;
        weatherClearTicksLeft = WEATHER_CLEAR_TICKS;
        setDeltaMovement(Vec3.ZERO);

        serverLevel.explode(getOwner(), center.x, center.y, center.z, FLAVOR_EXPLOSION_POWER, Level.ExplosionInteraction.TNT);

        AABB damageArea = new AABB(center, center).inflate(DAMAGE_RADIUS);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, damageArea,
                victim -> victim != getOwner() && victim.isAlive());
        DamageSource blastDamage = serverLevel.damageSources().thrown(this, getOwner());

        for (LivingEntity victim : victims) {
            victim.hurtServer(serverLevel, blastDamage, BONUS_DAMAGE);

            Vec3 away = victim.position().subtract(center);
            double distance = Math.max(away.length(), 0.5);
            Vec3 direction = away.scale(1.0 / distance);
            double falloff = Math.max(0.2, 1.0 - (distance / DAMAGE_RADIUS));
            double strength = KNOCKBACK_STRENGTH * falloff;

            Vec3 push = new Vec3(
                    direction.x * strength,
                    Math.max(direction.y, 0.5) * strength,
                    direction.z * strength
            );
            victim.setDeltaMovement(victim.getDeltaMovement().add(push));
        }

        serverLevel.sendParticles(SPIRIT_GREEN, center.x, center.y, center.z, 300, 6.0, 6.0, 6.0, 0.2);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.5F);

        clearWeather(serverLevel);

        queueSphereBlocks(BlockPos.containing(center));
    }

    /**
     * Dito na mismo nangyayari ang pag-clear ng weather — sa sandali ng tunay na
     * pagsabog, hindi na sa oras ng paghagis (SpiritBombItem). Pure visual-level lang
     * pala ang weather system sa version na ito (walang setRaining/setThundering na
     * anuman), kaya ito lang talaga ang tamang paraan.
     */
    private void clearWeather(ServerLevel serverLevel) {
        serverLevel.setRainLevel(0.0F);
        serverLevel.setThunderLevel(0.0F);
    }

    /** Pinupuno lang ang listahan ng coordinates — mabilis ito, wala pang destroyBlock dito. */
    private void queueSphereBlocks(BlockPos center) {
        int radiusSquared = DESTROY_RADIUS * DESTROY_RADIUS;
        for (int dx = -DESTROY_RADIUS; dx <= DESTROY_RADIUS; dx++) {
            for (int dy = -DESTROY_RADIUS; dy <= DESTROY_RADIUS; dy++) {
                for (int dz = -DESTROY_RADIUS; dz <= DESTROY_RADIUS; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radiusSquared) {
                        continue;
                    }
                    pendingBlocks.add(center.offset(dx, dy, dz));
                }
            }
        }
    }

    /** Tinatawag bawat tick habang "detonating" — BLOCKS_PER_TICK lang bawat tawag. */
    private void processPendingBlocks() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            this.discard();
            return;
        }

        int processed = 0;
        while (processed < BLOCKS_PER_TICK && !pendingBlocks.isEmpty()) {
            BlockPos pos = pendingBlocks.poll();
            BlockState state = serverLevel.getBlockState(pos);
            if (!state.isAir()) {
                float hardness = state.getDestroySpeed(serverLevel, pos);
                if (hardness >= 0) {
                    serverLevel.destroyBlock(pos, false);
                }
            }
            processed++;
        }

        // Patuloy na pinipilit na malinaw ang langit bawat tick (hindi isang beses
        // lang), para talagang manaig laban sa background weather cycle na humihila
        // pabalik ng ulan.
        if (weatherClearTicksLeft > 0) {
            clearWeather(serverLevel);
            weatherClearTicksLeft--;
        }

        if (pendingBlocks.isEmpty() && weatherClearTicksLeft <= 0) {
            this.discard();
        }
    }
}