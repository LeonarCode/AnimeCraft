package com.leonard.animecraft.item;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.gear.GearServer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Moon God Dream" (Tsukuyomi) — sa parehong mundo nangyayari ang panaginip:
 *  1. Panaginip: nakakulong ang target sa bakod at nasusunog sa shadow flame. Hindi siya
 *     makagalaw, at hindi siya mamamatay. Pulang gabi ang nakikita ng mga nasa paligid
 *     (client/MoonDreamSky — itsura lang, hindi ginagalaw ang totoong oras).
 *  2. Stun: wala na ang bakod at apoy, pero hindi pa rin siya makagalaw o makapanakit.
 *     Puwede na siyang mapatay rito.
 */
public final class MoonGodDreamEffects {
    private static final int DREAM_TICKS = 140; // ~7 segundo
    private static final int STUN_TICKS = 60; // 3 segundo
    private static final int MAX_CAGE_RADIUS = 8;
    private static final int GROUND_SEARCH_DEPTH = 6;
    // Walang shape update: hindi masisira ang kalahati ng matataas na halaman habang pinapalitan.
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final DustParticleOptions BLOOD_RED = new DustParticleOptions(0xB00018, 1.4F);
    private static final DustParticleOptions STUN_YELLOW = new DustParticleOptions(0xFFE066, 0.9F);
    private static final AttributeModifier NO_KNOCKBACK = new AttributeModifier(
            Animecraft.id("moon_god_dream"), 1.0, AttributeModifier.Operation.ADD_VALUE);

    /** Nasa target habang hawak siya: true = nananaginip, false = stunned. Naka-sync para sa langit at galaw. */
    public static final AttachmentType<Boolean> BOUND = AttachmentRegistry.create(Animecraft.id("moon_god_dream"),
            builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

    private static final Map<UUID, Dream> ACTIVE = new ConcurrentHashMap<>();

    private MoonGodDreamEffects() {
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> ACTIVE.values().removeIf(dream -> !dream.tick()));
        // Bago ang save, para walang bakod na maiiwan sa mundo.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ACTIVE.values().forEach(Dream::end);
            ACTIVE.clear();
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(MoonGodDreamEffects::allowDamage);
        ServerLivingEntityEvents.ALLOW_DEATH.register(MoonGodDreamEffects::allowDeath);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                level.isClientSide() || breakCage(level, player.getUUID(), pos, state));
    }

    /** Hindi makagalaw: nananaginip man o stunned. */
    public static boolean isBound(LivingEntity entity) {
        return entity.hasAttached(BOUND);
    }

    public static boolean isDreaming(LivingEntity entity) {
        return Boolean.TRUE.equals(entity.getAttached(BOUND));
    }

    /** Pansamantalang bakod ng panaginip: hindi dapat mahulog bilang item. */
    public static boolean isCage(Level level, BlockPos pos) {
        return ACTIVE.values().stream().anyMatch(dream -> dream.level == level && dream.cage.containsKey(pos));
    }

    /** False kapag may hawak pang panaginip ang caster o target. */
    public static boolean begin(ServerPlayer caster, LivingEntity target) {
        if (ACTIVE.containsKey(target.getUUID()) || isBound(caster)
                || ACTIVE.values().stream().anyMatch(dream -> dream.caster.equals(caster.getUUID()))
                || !(target.level() instanceof ServerLevel level)) {
            return false;
        }
        if (target instanceof ServerPlayer player) {
            GearServer.release(player, true);
        }
        target.stopRiding();

        Dream dream = new Dream(caster.getUUID(), target, level);
        ACTIVE.put(target.getUUID(), dream);
        target.setAttached(BOUND, true);
        AttributeInstance knockback = target.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.addOrUpdateTransientModifier(NO_KNOCKBACK);
        }
        dream.hold();
        dream.buildCage(); // bago ang apoy, para hindi mapunta sa puwesto ng bakod
        ShadowflameEffects.apply(target, caster, DREAM_TICKS);

        caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, DREAM_TICKS, 0, false, false));
        caster.addEffect(new MobEffectInstance(MobEffects.STRENGTH, DREAM_TICKS, 1, false, false));
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0F, 1.6F);
        return true;
    }

    private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true; // /kill at void
        }
        if (source.getEntity() instanceof LivingEntity attacker && isBound(attacker)) {
            return false; // walang kakayahang manakit ang hawak ng panaginip
        }
        Dream dream = ACTIVE.get(entity.getUUID());
        // Habang nananaginip, caster lang (kasama ang shadow flame niya) ang makakasakit.
        return dream == null || !dream.dreaming()
                || source.getEntity() != null && source.getEntity().getUUID().equals(dream.caster);
    }

    private static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
        Dream dream = ACTIVE.get(entity.getUUID());
        if (dream == null || !dream.dreaming() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        entity.setHealth(1.0F);
        return false;
    }

    /** Nababasag ng iba ang bakod pero walang nahuhulog na item; hindi ito mababasag ng nakakulong. */
    private static boolean breakCage(Level level, UUID breaker, BlockPos pos, BlockState state) {
        for (Dream dream : ACTIVE.values()) {
            if (dream.level == level && dream.cage.containsKey(pos) && state.is(Blocks.NETHER_BRICK_FENCE)) {
                if (!dream.target.getUUID().equals(breaker)) {
                    level.removeBlock(pos, false);
                }
                return false;
            }
        }
        return true;
    }

    private static final class Dream {
        private final UUID caster;
        private final LivingEntity target;
        private final ServerLevel level;
        private final Vec3 anchor;
        private final Map<BlockPos, BlockState> cage = new LinkedHashMap<>(); // puwesto -> dating laman
        private int ticks;

        private Dream(UUID caster, LivingEntity target, ServerLevel level) {
            this.caster = caster;
            this.target = target;
            this.level = level;
            this.anchor = onGround(level, target);
        }

        /** Ibinababa ang lumilipad o tumatalon, para nasa lupa ang kulungan at apoy. */
        private static Vec3 onGround(ServerLevel level, LivingEntity target) {
            BlockPos feet = target.blockPosition();
            for (int depth = 1; !target.onGround() && depth <= GROUND_SEARCH_DEPTH; depth++) {
                BlockPos below = feet.below(depth);
                if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                    return new Vec3(target.getX(), below.getY() + 1, target.getZ());
                }
            }
            return target.position();
        }

        private boolean dreaming() {
            return ticks < DREAM_TICKS;
        }

        private boolean tick() {
            if (target.isRemoved() || !target.isAlive() || target.level() != level || ticks >= DREAM_TICKS + STUN_TICKS) {
                end();
                return false;
            }
            ticks++;
            if (ticks == DREAM_TICKS) {
                wakeUp();
            }
            hold();
            if (dreaming()) {
                if (ticks % 4 == 0) {
                    level.sendParticles(BLOOD_RED, anchor.x, anchor.y + target.getBbHeight() + 0.4, anchor.z,
                            3, 1.2, 0.8, 1.2, 0.0);
                }
            } else {
                stunStars();
            }
            return true;
        }

        private void hold() {
            if (target.position().distanceToSqr(anchor) > 0.01) {
                target.teleportTo(anchor.x, anchor.y, anchor.z);
            }
            target.setDeltaMovement(Vec3.ZERO);
            target.resetFallDistance();
            if (target instanceof Creeper creeper) {
                creeper.setSwellDir(-1);
            }
        }

        private void stunStars() {
            double y = anchor.y + target.getBbHeight() + 0.35;
            double radius = 0.25 + target.getBbWidth() * 0.4;
            for (int i = 0; i < 3; i++) {
                double angle = ticks * 0.35 + i * Math.PI * 2 / 3;
                level.sendParticles(STUN_YELLOW, anchor.x + Math.cos(angle) * radius, y,
                        anchor.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0.0);
            }
        }

        private void wakeUp() {
            removeCage();
            ShadowflameEffects.extinguish(target);
            target.clearFire();
            target.setAttached(BOUND, false);
            level.playSound(null, anchor.x, anchor.y, anchor.z,
                    SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        }

        private void end() {
            if (dreaming()) {
                removeCage();
                ShadowflameEffects.extinguish(target);
            }
            target.removeAttached(BOUND);
            AttributeInstance knockback = target.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            if (knockback != null) {
                knockback.removeModifier(NO_KNOCKBACK.id());
            }
        }

        private void buildCage() {
            BlockPos center = BlockPos.containing(anchor);
            int radius = Math.clamp((int) Math.ceil(target.getBbWidth() / 2 + 1), 2, MAX_CAGE_RADIUS);
            int height = Math.max(2, (int) Math.ceil(target.getBbHeight()));
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
                        boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                        buildColumn(center.offset(dx, 0, dz), corner ? height + 1 : height);
                    }
                }
            }
            for (BlockPos pos : cage.keySet()) {
                level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), QUIET);
            }
        }

        /** Sinusundan ang lupa pababa para walang butas sa ilalim kapag palusong. */
        private void buildColumn(BlockPos feet, int height) {
            BlockPos bottom = feet;
            while (feet.getY() - bottom.getY() < 3 && canPlace(bottom.below())) {
                bottom = bottom.below();
            }
            for (int y = bottom.getY(); y < feet.getY() + height; y++) {
                BlockPos pos = new BlockPos(feet.getX(), y, feet.getZ());
                boolean occupied = !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty();
                if (canPlace(pos) && !occupied) {
                    cage.put(pos, level.getBlockState(pos));
                    level.setBlock(pos, Blocks.NETHER_BRICK_FENCE.defaultBlockState(), QUIET);
                }
            }
        }

        private boolean canPlace(BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.canBeReplaced() && state.getFluidState().isEmpty() && !state.is(Blocks.SOUL_FIRE);
        }

        private void removeCage() {
            cage.forEach((pos, original) -> {
                BlockState now = level.getBlockState(pos);
                if (now.is(Blocks.NETHER_BRICK_FENCE) || now.isAir()) {
                    level.setBlock(pos, original, QUIET);
                }
            });
            cage.clear();
        }
    }
}
