package com.leonard.animecraft.sword;

import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.item.MoonGodDreamEffects;
import com.leonard.animecraft.entity.DuskLanceEntity;
import com.leonard.animecraft.entity.TurtleWaveEntity;
import com.leonard.animecraft.jutsu.JutsuServer;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordFxPayload.Kind;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Hiwa (left-click, 3-hit combo) at mga tumatakbong signature move. Server ang may-ari ng lahat ng tama. */
public final class SwordServer {
    private static final double REACH = 3.7;
    private static final double HALF_ANGLE = Math.toRadians(75);
    private static final int SLASH_COOLDOWN = 10; // kasinghaba ng invulnerability ng natamaan
    private static final int COMBO_WINDOW = 28;
    private static final float FINISHER_BONUS = 1.35F;
    private static final double CHAIN_RANGE = 5.0;
    private static final double FX_RANGE = 96;

    private record Combo(int step, int tick) {
    }

    private static final Map<UUID, Combo> COMBOS = new HashMap<>();
    private static final List<SwordMove> MOVES = new ArrayList<>();

    private SwordServer() {
    }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(SwordSlashPayload.TYPE, SwordSlashPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SwordFxPayload.TYPE, SwordFxPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SwordSlashPayload.TYPE,
                (payload, context) -> slash(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(server ->
                List.copyOf(MOVES).forEach(move -> {
                    if (!move.tick()) {
                        MOVES.remove(move);
                    }
                }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            COMBOS.remove(handler.player.getUUID());
            MOVES.removeIf(move -> move.player == handler.player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            COMBOS.clear();
            MOVES.clear();
        });
    }

    public static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !MoonGodDreamEffects.isBound(player)
                && !JutsuServer.isCasting(player) && !TurtleWaveEntity.isActive(player) && !DuskLanceEntity.isActive(player)
                && MOVES.stream().noneMatch(move -> move.player == player && move.busy());
    }

    /** Isang left-click. False kapag walang hawak na espadang anime, may cooldown, o may ginagawa pang move. */
    public static boolean slash(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        int now = player.level().getServer().getTickCount();
        Combo last = COMBOS.get(player.getUUID());
        if (!(stack.getItem() instanceof AnimeSwordItem sword) || !canAct(player)
                || last != null && now - last.tick < SLASH_COOLDOWN) {
            return false;
        }
        int step = last == null || now - last.tick > COMBO_WINDOW ? 0 : (last.step + 1) % 3;
        COMBOS.put(player.getUUID(), new Combo(step, now));

        SwordStyle style = sword.style();
        boolean finisher = step == 2;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        // Water Wheel: buong bilog ang pangatlong hiwa ng tubig, kaya pati likod ay tinatamaan.
        boolean allAround = finisher && style == SwordStyle.WATER;
        List<LivingEntity> victims = targets(player, new AABB(eye, eye).inflate(REACH + 2),
                victim -> inSlash(victim, eye, look, allAround) && player.hasLineOfSight(victim));
        for (LivingEntity victim : victims) {
            if (hurt(player, stack, victim, finisher ? FINISHER_BONUS : 1.0F)) {
                push(victim, look, finisher ? 0.5 : 0.15);
                onSlashHit(player, stack, style, victim, finisher, victims);
            }
        }

        fx(player, style, Kind.values()[step], eye, player.getYRot(), player.getXRot(), 0);
        slashSound(player, style, finisher);
        if (finisher && style == SwordStyle.GETSUGA) {
            MOVES.add(SwordMove.wave(player, stack));
        }
        return true;
    }

    private static void onSlashHit(ServerPlayer player, ItemStack stack, SwordStyle style, LivingEntity victim,
                                   boolean finisher, List<LivingEntity> alreadyHit) {
        switch (style) {
            case FLAME -> victim.igniteForSeconds(finisher ? 5 : 3);
            case WATER -> victim.clearFire();
            case LIGHTNING, HAGOROMO -> {
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 1), player);
                if (finisher) {
                    chain(player, stack, style, victim, alreadyHit);
                }
            }
            case GETSUGA, FLASH -> {
            }
        }
    }

    /** Tatalon ang kidlat sa pinakamalapit na mob na hindi pa natamaan ng hiwa. */
    private static void chain(ServerPlayer player, ItemStack stack, SwordStyle style, LivingEntity from,
                              List<LivingEntity> alreadyHit) {
        targets(player, from.getBoundingBox().inflate(CHAIN_RANGE),
                next -> !alreadyHit.contains(next) && from.hasLineOfSight(next)).stream()
                .min(Comparator.comparingDouble(from::distanceToSqr))
                .ifPresent(next -> {
                    if (hurt(player, stack, next, 0.6F)) {
                        impact(player, style, center(next));
                    }
                });
    }

    private static boolean inSlash(LivingEntity victim, Vec3 eye, Vec3 look, boolean allAround) {
        AABB box = victim.getBoundingBox();
        Vec3 nearest = new Vec3(Math.clamp(eye.x, box.minX, box.maxX), Math.clamp(eye.y, box.minY, box.maxY),
                Math.clamp(eye.z, box.minZ, box.maxZ)).subtract(eye);
        double distance = nearest.length();
        if (distance > REACH) {
            return false;
        }
        Vec3 toward = distance < 1.0E-3 ? look : box.getCenter().subtract(eye).normalize();
        return allAround || toward.dot(look) >= Math.cos(HALF_ANGLE);
    }

    /** Signature move. False kapag hindi makagalaw ang player o may ginagawa pa. */
    static boolean cast(ServerPlayer player, ItemStack stack, SwordStyle style) {
        if (!canAct(player)) {
            return false;
        }
        MOVES.add(SwordMove.signature(player, stack, style));
        fx(player, style, Kind.WINDUP, player.getEyePosition(), player.getYRot(), player.getXRot(), 0);
        switch (style) {
            case GETSUGA -> play(player, SoundEvents.WARDEN_SONIC_CHARGE, 0.8F, 1.7F);
            case WATER -> play(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.9F, 0.8F);
            case FLAME -> play(player, SoundEvents.FIRECHARGE_USE, 1.0F, 0.6F);
            case LIGHTNING, HAGOROMO -> play(player, SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 1.9F);
        }
        return true;
    }

    private static void slashSound(ServerPlayer player, SwordStyle style, boolean finisher) {
        float pitch = finisher ? 0.8F : 1.0F + player.getRandom().nextFloat() * 0.15F;
        play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, pitch);
        switch (style) {
            case GETSUGA -> play(player, SoundEvents.WITHER_SHOOT, 0.25F, pitch * 1.5F);
            case WATER -> play(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.5F, pitch * 1.4F);
            case FLAME -> play(player, SoundEvents.BLAZE_SHOOT, 0.4F, pitch);
            case LIGHTNING, HAGOROMO -> play(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.25F, pitch * 1.8F);
        }
    }

    /** Dilaw na kislap ng teleport ng kunai mula from hanggang to (sa paa); strike = may dalawang hiwang magkakrus. */
    public static void flash(ServerPlayer player, Vec3 from, Vec3 to, boolean strike) {
        Vec3 path = to.subtract(from);
        float yaw = (float) Math.toDegrees(Math.atan2(-path.x, path.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(path.y, path.horizontalDistance()));
        fx(player, SwordStyle.FLASH, Kind.LAUNCH, from, yaw, pitch, (float) path.length());
        if (strike) {
            fx(player, SwordStyle.FLASH, Kind.SLASH_1, player.getEyePosition(), player.getYRot(), player.getXRot(), 0);
            fx(player, SwordStyle.FLASH, Kind.SLASH_2, player.getEyePosition(), player.getYRot(), player.getXRot(), 0);
            play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.5F);
        }
    }

    // --- Pinagsasaluhan ng hiwa, ng SwordMove, at ng mga jutsu ---

    public static List<LivingEntity> targets(ServerPlayer player, AABB area, Predicate<LivingEntity> filter) {
        return player.level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity != player && entity.isAlive() && !entity.isSpectator()
                        && !GearServer.isOwn(player, entity) && filter.test(entity));
    }

    /** Damage ng espada (kasama ang Strength at enchantments) na pinarami. */
    static boolean hurt(ServerPlayer player, ItemStack stack, LivingEntity victim, float multiplier) {
        ServerLevel level = player.level();
        DamageSource source = level.damageSources().playerAttack(player);
        float base = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return victim.hurtServer(level, source,
                EnchantmentHelper.modifyDamage(level, stack, victim, source, base) * multiplier);
    }

    /** Gaya ng hurt, pero hindi nababawasan kahit kakatama lang ng ibang atake. */
    static boolean hurtFully(ServerPlayer player, ItemStack stack, LivingEntity victim, float multiplier) {
        ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
        return hurt(player, stack, victim, multiplier);
    }

    static void push(LivingEntity victim, Vec3 direction, double strength) {
        victim.push(direction.x * strength, 0.1 + strength * 0.2, direction.z * strength);
    }

    public static Vec3 center(LivingEntity entity) {
        return entity.getBoundingBox().getCenter();
    }

    static boolean open(ServerPlayer player, Vec3 from, Vec3 to) {
        return clip(player, from, to).getType() == HitResult.Type.MISS;
    }

    public static BlockHitResult clip(LivingEntity player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    static void impact(ServerPlayer player, SwordStyle style, Vec3 pos) {
        fx(player, style, Kind.IMPACT, pos, player.getYRot(), 0, 0);
    }

    static void fx(ServerPlayer player, SwordStyle style, Kind kind, Vec3 origin, float yaw, float pitch, float length) {
        SwordFxPayload payload = SwordFxPayload.of(player.getId(), style, kind, origin, yaw, pitch, length);
        for (ServerPlayer viewer : PlayerLookup.around(player.level(), origin, FX_RANGE)) {
            if (ServerPlayNetworking.canSend(viewer, SwordFxPayload.TYPE)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    public static void play(LivingEntity player, SoundEvent sound, float volume, float pitch) {
        playAt(player, player.position(), sound, volume, pitch);
    }

    public static void playAt(LivingEntity player, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
