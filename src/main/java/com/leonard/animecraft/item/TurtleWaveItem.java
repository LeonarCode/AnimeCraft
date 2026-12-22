package com.leonard.animecraft.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * "Turtle Wave" (konsepto: Kamehameha) — instant na malaking blue laser beam, hindi
 * thrown projectile kundi direktang hitscan (parehong "raycast + AOE" na pamilya ng
 * pattern gamit sa ShadowflameBrandItem/MoonGodDreamItem/GravityTombItem), dahil agad
 * na dapat lumabas ang beam sa tinitingnan mo, hindi lumilipad nang mabagal.
 *
 * Sinisira nito ANG LAHAT ng blocks sa daanan (silindro-hugis na tunnel sa paligid ng
 * tuwid na linya) MALIBAN sa mga hindi talaga masisira (bedrock at katulad) — walang
 * hardness cap dito dahil "pinakamalakas at destructive" talaga ang hiningi. Walang
 * item drops ang mga nasirang blocks (performance — libo-libong block ang nasisira
 * bawat gamit, baka mag-overload ng dropped-item entities kung may drops pa).
 */
public class TurtleWaveItem extends Item {
    private static final DustParticleOptions BEAM_BLUE = new DustParticleOptions(0x29B6F6, 3.5F);
    private static final double RANGE = 40.0;
    private static final double BEAM_RADIUS = 2.5;
    private static final double STEP = 1.5; // pagitan ng bawat "segment" sa buong haba ng beam
    private static final float BONUS_DAMAGE = 50.0F;
    private static final double KNOCKBACK_STRENGTH = 3.0;
    private static final int COOLDOWN_TICKS = 360; // 18 segundo — isa sa pinakamalakas sa mod

    public TurtleWaveItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }

        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        if (!(serverPlayer.level() instanceof ServerLevel serverLevel)) {
            return InteractionResult.FAIL;
        }

        Vec3 start = serverPlayer.getEyePosition();
        Vec3 look = serverPlayer.getLookAngle();

        fireBeam(serverLevel, serverPlayer, start, look);

        serverPlayer.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        return InteractionResult.SUCCESS;
    }

    private void fireBeam(ServerLevel serverLevel, ServerPlayer caster, Vec3 start, Vec3 look) {
        int steps = (int) (RANGE / STEP);
        DamageSource beamDamage = serverLevel.damageSources().playerAttack(caster);
        Set<LivingEntity> alreadyHit = new HashSet<>();

        for (int i = 1; i <= steps; i++) {
            Vec3 point = start.add(look.scale(i * STEP));

            serverLevel.sendParticles(BEAM_BLUE, point.x, point.y, point.z, 4, 0.25, 0.25, 0.25, 0.0);
            serverLevel.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0.05, 0.05, 0.05, 0.0);

            carveBeamBlocks(serverLevel, point);

            AABB hitBox = new AABB(point, point).inflate(BEAM_RADIUS);
            List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, hitBox,
                    entity -> entity != caster && entity.isAlive() && !alreadyHit.contains(entity));

            for (LivingEntity victim : victims) {
                alreadyHit.add(victim);
                victim.hurtServer(serverLevel, beamDamage, BONUS_DAMAGE);

                Vec3 push = look.scale(KNOCKBACK_STRENGTH);
                victim.setDeltaMovement(victim.getDeltaMovement().add(push.x, Math.max(push.y, 0.3), push.z));
            }
        }

        serverLevel.playSound(null, start.x, start.y, start.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.6F, 1.4F);
    }

    /** Silindro-hugis na pagsira ng blocks sa paligid ng puntong ito sa beam. */
    private void carveBeamBlocks(ServerLevel serverLevel, Vec3 point) {
        BlockPos center = BlockPos.containing(point);
        int radius = (int) Math.ceil(BEAM_RADIUS);
        double radiusSquared = BEAM_RADIUS * BEAM_RADIUS;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radiusSquared) {
                        continue;
                    }
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = serverLevel.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    float hardness = state.getDestroySpeed(serverLevel, pos);
                    if (hardness < 0) {
                        continue; // bedrock at iba pang hindi masisirang blocks — laktawan
                    }
                    serverLevel.destroyBlock(pos, false); // walang item drops — libo-libo kasi ang block
                }
            }
        }
    }
}
