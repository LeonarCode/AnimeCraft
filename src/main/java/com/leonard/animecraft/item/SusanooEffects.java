package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.SusanooArrowEntity;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.gear.GearServer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Epekto ng Susanoo sa mundo:
 * 1) Hinaharang ng guardian ang damage na dapat sana tumama sa may-ari.
 * 2) Bawat left-click ng may-ari ay malaking hiwa, sa halip na normal na suntok o pagmimina.
 * 3) Palasong inilalabas pagkatapos mahila ang bow.
 * Ang oras ng bawat galaw ay nasa SusanooEntity; ang itsura ay nasa client/susanoo.
 */
public final class SusanooEffects {
    public static final double SLASH_RADIUS = 7.0;

    private static final double SLASH_HALF_ANGLE = Math.toRadians(65);
    private static final double BLOCK_HALF_HEIGHT = 1.6; // mula mata hanggang paa: hindi nadadamay ang sahig
    private static final double MOB_HALF_HEIGHT = 2.5;
    private static final float SLASH_DAMAGE = 10.0F;
    private static final double ARROW_START = 3.0;
    private static final float ARROW_SPEED = 3.2F;

    private SusanooEffects() {
    }

    public static void initialize() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(SusanooEffects::redirectDamage);
        PayloadTypeRegistry.serverboundPlay().register(SusanooSlashPayload.TYPE, SusanooSlashPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SusanooSlashPayload.TYPE,
                (payload, context) -> slash(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(SusanooDismissPayload.TYPE, SusanooDismissPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SusanooDismissPayload.TYPE,
                (payload, context) -> dismiss(context.player()));
        // Hindi na ito ipinapadala ng client natin (SusanooAttackMixin); panigurado lang sa server.
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> blockNormalAttack(player));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> blockNormalAttack(player));
    }

    private static InteractionResult blockNormalAttack(Player player) {
        return player instanceof ServerPlayer && SusanooEntity.of(player) != null
                ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    private static boolean redirectDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) {
            return true;
        }
        SusanooEntity guardian = SusanooEntity.of(player);
        if (guardian == null) {
            return true;
        }
        guardian.hurtServer(player.level(), source, amount);
        return false;
    }

    /** Babalik sa normal ang player. False kapag walang aktibong Susanoo. */
    public static boolean dismiss(ServerPlayer player) {
        SusanooEntity guardian = SusanooEntity.of(player);
        if (guardian == null) {
            return false;
        }
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.POOF,
                guardian.getX(), guardian.getY() + 1.0, guardian.getZ(), 30, 0.5, 1.0, 0.5, 0.05);
        level.playSound(null, guardian.getX(), guardian.getY(), guardian.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
        guardian.discard();
        return true;
    }

    /** False kapag walang Susanoo, abala pa ito, o hindi makagalaw ang player. */
    public static boolean slash(ServerPlayer player) {
        SusanooEntity guardian = SusanooEntity.of(player);
        return guardian != null && player.isAlive() && !player.isSpectator()
                && !MoonGodDreamEffects.isBound(player) && guardian.startSlash();
    }

    /** Ang mismong tama: hugis-pamaypay na hiwa sa harap, nakahilig kasama ng tingin. */
    public static void strike(ServerPlayer player, float yaw, float pitch) {
        ServerLevel level = player.level();
        Vec3 center = player.getEyePosition();
        Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 up = Vec3.directionFromRotation(pitch - 90, yaw);
        Vec3 right = forward.cross(up);

        cutBlocks(player, level, center, forward, up, right);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(SLASH_RADIUS + 2),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator()
                        && !GearServer.isOwn(player, entity))) {
            if (inSlash(victim, center, forward, up, right)) {
                float damage = Math.max(SLASH_DAMAGE, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE));
                if (victim.hurtServer(level, level.damageSources().playerAttack(player), damage)) {
                    victim.setDeltaMovement(victim.getDeltaMovement().add(forward.x * 0.9, 0.3, forward.z * 0.9));
                    Vec3 middle = victim.getBoundingBox().getCenter();
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, middle.x, middle.y, middle.z,
                            20, 0.4, 0.5, 0.4, 0.4);
                }
            }
        }
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    private static void cutBlocks(ServerPlayer player, ServerLevel level, Vec3 center,
                                  Vec3 forward, Vec3 up, Vec3 right) {
        if (!player.mayBuild()) {
            return;
        }
        int reach = (int) Math.ceil(SLASH_RADIUS);
        BlockPos middle = BlockPos.containing(center);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -reach, -reach),
                middle.offset(reach, reach, reach))) {
            Vec3 offset = Vec3.atCenterOf(pos).subtract(center);
            if (offset.length() > SLASH_RADIUS || Math.abs(offset.dot(up)) > BLOCK_HALF_HEIGHT
                    || !inFan(offset, forward, right)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            // Negatibo ang hardness ng mga hindi nasisira (hal. bedrock).
            if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F
                    && level.mayInteract(player, pos) && !MoonGodDreamEffects.isCage(level, pos)) {
                level.destroyBlock(pos, !player.isCreative(), player);
            }
        }
    }

    private static boolean inFan(Vec3 offset, Vec3 forward, Vec3 right) {
        return Math.abs(Math.atan2(offset.dot(right), offset.dot(forward))) <= SLASH_HALF_ANGLE;
    }

    private static boolean inSlash(LivingEntity victim, Vec3 center, Vec3 forward, Vec3 up, Vec3 right) {
        AABB box = victim.getBoundingBox();
        Vec3 nearest = new Vec3(Math.clamp(center.x, box.minX, box.maxX), Math.clamp(center.y, box.minY, box.maxY),
                Math.clamp(center.z, box.minZ, box.maxZ)).subtract(center);
        double distance = nearest.length();
        return distance < 1.5 || distance <= SLASH_RADIUS && Math.abs(nearest.dot(up)) <= MOB_HALF_HEIGHT
                && inFan(box.getCenter().subtract(center), forward, right);
    }

    /** Lalabas ang palaso sa harap ng may-ari, papunta sa tinitingnan niya sa sandali ng pagbitaw. */
    public static void releaseArrow(ServerPlayer player) {
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        HitResult wall = level.clip(new ClipContext(eye, eye.add(look.scale(ARROW_START)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 start = wall.getType() == HitResult.Type.MISS ? wall.getLocation() : eye.add(look.scale(0.3));

        ItemStack stack = new ItemStack(ModItems.SUSANOO_ARROW_HEAD);
        SusanooArrowEntity arrow = new SusanooArrowEntity(level, player, stack);
        arrow.setPos(start);
        Projectile.spawnProjectileUsingShoot(arrow, level, stack, look.x, look.y, look.z, ARROW_SPEED, 0.0F);

        level.sendParticles(ParticleTypes.REVERSE_PORTAL, start.x, start.y, start.z, 40, 0.2, 0.6, 0.2, 0.25);
        level.playSound(null, eye.x, eye.y, eye.z,
                SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.6F, 0.5F);
        level.playSound(null, eye.x, eye.y, eye.z,
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.5F, 1.6F);
    }
}
