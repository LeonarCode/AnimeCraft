package com.leonard.animecraft.gear;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.entity.ShadowCloneEntity;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.mixin.FloatingCountAccessor;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server ang may-ari ng cables at damage. Ang mismong galaw ay nasa client ng may suot
 * (GearFlight), dahil client din ang pinagkakatiwalaan ng Minecraft sa galaw ng player.
 */
public final class GearServer {
    public static final double RANGE = 40.0;

    private static final double BREAK_RANGE = 48.0;
    private static final double TELEPORT_DISTANCE = 10.0; // mas malayo rito sa isang tick: teleport, hindi lipad
    private static final int SAFE_LANDING_TICKS = 40;

    /** Naka-sync sa lahat para makita rin ng iba ang cables. Hindi sine-save, kaya wala nang cable pag-relog. */
    public static final AttachmentType<GearState> STATE = AttachmentRegistry.create(Animecraft.id("gear_state"),
            builder -> builder.syncWith(GearState.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Naroon lang kapag nakatago ang mga espada. Hindi rin sine-save: nakalabas ulit ang espada pag-relog. */
    public static final AttachmentType<Boolean> SHEATHED = AttachmentRegistry.create(Animecraft.id("gear_sheathed"),
            builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

    private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();

    private GearServer() {
    }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(ReleaseCablePayload.TYPE, ReleaseCablePayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ReleaseCablePayload.TYPE,
                (payload, context) -> release(context.player(), payload.all()));
        PayloadTypeRegistry.serverboundPlay().register(ToggleBladesPayload.TYPE, ToggleBladesPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleBladesPayload.TYPE,
                (payload, context) -> toggleBlades(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(server ->
                server.getPlayerList().getPlayers().forEach(GearServer::tickPlayer));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                FLIGHTS.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> FLIGHTS.clear());
    }

    public static GearState state(Player player) {
        return player.getAttachedOrElse(STATE, GearState.EMPTY);
    }

    /** Magpaputok papunta sa tinitingnan. False kapag walang tinamaang block. */
    public static boolean fire(ServerPlayer player) {
        if (!GearHands.canUseCables(player)) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        play(player, SoundEvents.CROSSBOW_SHOOT, 0.8F, 1.5F);
        if (hit.getType() == HitResult.Type.MISS) {
            return false;
        }
        player.setAttached(STATE, state(player).fire(hit.getLocation(), hit.getBlockPos().immutable()));
        Vec3 anchor = hit.getLocation();
        player.level().sendParticles(ParticleTypes.CRIT, anchor.x, anchor.y, anchor.z, 8, 0.1, 0.1, 0.1, 0.2);
        player.level().playSound(null, anchor.x, anchor.y, anchor.z,
                SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.0F, 1.6F);
        return true;
    }

    public static void release(ServerPlayer player, boolean all) {
        GearState state = state(player);
        if (state.attached()) {
            player.setAttached(STATE, all ? state.releaseAll() : state.releaseOldest());
            play(player, SoundEvents.CHAIN_BREAK, 0.7F, 1.7F);
        }
    }

    /** Itago o ilabas ang mga espada. Bawal magtago habang lumilipad: mawawala ang proteksyon sa pagbagsak. */
    public static boolean toggleBlades(ServerPlayer player) {
        if (!GearHands.isWearing(player) || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (player.hasAttached(SHEATHED)) {
            player.removeAttached(SHEATHED);
            play(player, SoundEvents.ARMOR_EQUIP_IRON.value(), 1.0F, 1.6F);
            return true;
        }
        boolean flying = state(player).attached() || FLIGHTS.containsKey(player.getUUID());
        if (flying && !player.onGround() && !player.isInWater()) {
            player.sendOverlayMessage(Component.translatable("message.animecraft.land_to_sheathe"));
            return false;
        }
        release(player, true);
        player.setAttached(SHEATHED, true);
        play(player, SoundEvents.ARMOR_EQUIP_IRON.value(), 1.0F, 1.1F);
        return true;
    }

    public static void tickPlayer(ServerPlayer player) {
        if (player.hasAttached(SHEATHED) && !GearHands.isWearing(player)) {
            player.removeAttached(SHEATHED); // sa susunod na suot, nakalabas ulit ang mga espada
        }
        Flight flight = FLIGHTS.get(player.getUUID());
        GearState state = state(player);
        if (flight == null && !state.attached()) {
            return; // karaniwang player; walang babantayan
        }
        if (flight == null) {
            flight = new Flight(player);
            FLIGHTS.put(player.getUUID(), flight);
        }
        if (!GearHands.canUseCables(player) || flight.level != player.level()) {
            player.removeAttached(STATE);
            FLIGHTS.remove(player.getUUID());
            return;
        }

        state = dropBrokenCables(player, state);
        if (state.attached()) {
            flight.safeTicks = SAFE_LANDING_TICKS;
            player.resetFallDistance();
        } else if (flight.safeTicks > 0) {
            flight.safeTicks--;
            player.resetFallDistance();
        }

        // Kasama ang gas boost pagkatapos bumitaw: lehitimong lipad pa rin hanggang paglapag.
        ((FloatingCountAccessor) player.connection).animecraft$setAboveGroundTickCount(0);

        if (!player.onGround()) {
            slashAlongPath(player, flight);
        } else {
            flight.inside.clear();
        }
        flight.lastPos = player.position();
        if (!state.attached() && (player.onGround() || player.getAbilities().flying)) {
            FLIGHTS.remove(player.getUUID());
        }
    }

    private static GearState dropBrokenCables(ServerPlayer player, GearState state) {
        ServerLevel level = player.level();
        var kept = state.cables().stream()
                .filter(cable -> cable.anchor().distanceTo(player.position()) <= BREAK_RANGE
                        && !level.getBlockState(cable.block()).getCollisionShape(level, cable.block()).isEmpty())
                .toList();
        if (kept.size() == state.cables().size()) {
            return state;
        }
        GearState next = new GearState(kept, state.nextLeft());
        player.setAttached(STATE, next);
        play(player, SoundEvents.CHAIN_BREAK, 0.7F, 1.4F);
        return next;
    }

    /** Hinihiwa ang bawat bagong nadaanan. Maaari lang silang tamaan ulit kapag nakalayo muna ang player. */
    private static void slashAlongPath(ServerPlayer player, Flight flight) {
        Vec3 center = new Vec3(0, player.getBbHeight() * 0.5, 0);
        Vec3 from = flight.lastPos.add(center);
        Vec3 to = player.position().add(center);
        double speed = from.distanceTo(to);
        if (speed > TELEPORT_DISTANCE) {
            flight.inside.clear();
            return;
        }
        ServerLevel level = player.level();
        float damage = GearPhysics.damageFor(speed);
        Set<Integer> inside = new HashSet<>();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(3.0),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator() && !isOwn(player, entity))) {
            if (!GearPhysics.crosses(from, to, entity.getBoundingBox())) {
                continue;
            }
            // Mabagal na pagdaan: hindi pa bilang na tama, para tatablan pa rin kapag bumilis.
            if (!flight.inside.contains(entity.getId()) && damage <= 0) {
                continue;
            }
            if (inside.add(entity.getId()) && !flight.inside.contains(entity.getId())) {
                slash(player, level, entity, damage);
            }
        }
        flight.inside = inside;
    }

    private static void slash(ServerPlayer player, ServerLevel level, LivingEntity entity, float damage) {
        entity.hurtServer(level, level.damageSources().playerAttack(player), damage);
        player.swing(InteractionHand.MAIN_HAND, player.getMainHandItem().getAttackAnimation(), true);
        Vec3 middle = entity.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, middle.x, middle.y, middle.z, 3, 0.4, 0.3, 0.4, 0.0);
        level.sendParticles(ParticleTypes.CRIT, middle.x, middle.y, middle.z, 14, 0.3, 0.4, 0.3, 0.5);
        level.playSound(null, middle.x, middle.y, middle.z,
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.3F);
    }

    /** Sariling clone, Susanoo o alaga: hindi dapat matamaan ng sariling atake. */
    public static boolean isOwn(Player player, LivingEntity entity) {
        return switch (entity) {
            case ShadowCloneEntity clone -> player.getUUID().equals(clone.getOwnerUUID());
            case SusanooEntity susanoo -> player.getUUID().equals(susanoo.getOwnerUUID());
            case OwnableEntity pet -> pet.getOwnerReference() != null
                    && player.getUUID().equals(pet.getOwnerReference().getUUID());
            default -> false;
        };
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Pansamantalang tala ng isang lipad, mula unang kabit hanggang paglapag. */
    private static final class Flight {
        private final ServerLevel level;
        private Vec3 lastPos;
        private Set<Integer> inside = new HashSet<>();
        private int safeTicks;

        private Flight(ServerPlayer player) {
            this.level = player.level();
            this.lastPos = player.position();
        }
    }
}
