package com.leonard.animecraft.titan;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.SkyCorpsEntity;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.item.MoonGodDreamEffects;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Titan Shift — ang player mismo ang nagiging titan: lumalaki ang katawan at tanaw niya, may sariling buhay ang
 * titan, at mga kamao ang gamit sa halip na items. Batok ang kahinaan, at doon nakatutok ang Sky Corps.
 * Walang tagal: natatapos sa G, o kapag naubos ang buhay ng titan.
 */
public final class TitanShift {
    public static final float MAX_HEALTH = 200;
    public static final AttachmentType<TitanForm> FORM = AttachmentRegistry.create(Animecraft.id("titan_form"),
            builder -> builder.syncWith(TitanForm.STREAM_CODEC, AttachmentSyncPredicate.all()));

    private static final Identifier MODIFIER = Animecraft.id("titan_form");
    private static final double SCALE = 5; // 9 blocks ang taas
    private static final double WIDTH = 0.6 * SCALE;
    private static final double HEIGHT = 1.8 * SCALE;
    private static final float NAPE_MULTIPLIER = 2.5F;
    private static final float HIDE_MULTIPLIER = 0.5F;
    private static final int HURT_COOLDOWN = 10;
    private static final int HEAL_DELAY = 100;
    private static final double REACH = 12;
    private static final double FIST = 2.2;
    private static final float PUNCH_DAMAGE = 18;
    private static final double PUNCH_CRATER = 1.7;
    private static final float SMASH_DAMAGE = 40;
    private static final double SMASH_RADIUS = 5.5;
    private static final double SMASH_CRATER = 2.5;
    private static final int SMASH_COOLDOWN = 100;
    private static final int REVERT_COOLDOWN = 60;
    private static final int BEATEN_COOLDOWN = 600;
    private static final int FIRST_SQUAD = 200;
    private static final int NEXT_SQUAD = 900;
    private static final int SQUAD_SIZE = 3;
    private static final double SQUAD_RANGE = 48;

    private static final Map<UUID, Body> BODIES = new HashMap<>();

    /** Kalagayan ng titan na server lang ang may alam. */
    private static final class Body {
        private final ServerPlayer player;
        private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("bossbar.animecraft.titan_form"),
                BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
        private float health = MAX_HEALTH;
        private int age;
        private int hurtAge = -HEAL_DELAY;
        private float lastHurt;
        private int smashReady;
        private int squadAge = FIRST_SQUAD;
        private boolean leftNext;
        private double stride;
        private Vec3 last;

        private Body(ServerPlayer player) {
            this.player = player;
            last = player.position();
        }
    }

    private TitanShift() {
    }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TitanCommandPayload.TYPE, TitanCommandPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TitanCommandPayload.TYPE, (payload, context) -> {
            switch (payload.command()) {
                case TitanCommandPayload.PUNCH -> attack(context.player(), false);
                case TitanCommandPayload.SMASH -> attack(context.player(), true);
                case TitanCommandPayload.REVERT -> revert(context.player());
                default -> {
                }
            }
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(TitanShift::absorb);
        ServerTickEvents.END_SERVER_TICK.register(TitanShift::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BODIES.clear());
        // Mga kamao lang ang gamit ng titan. Hindi na ito ipinapadala ng client natin; panigurado lang sa server.
        UseItemCallback.EVENT.register((player, level, hand) -> titanOnly(player));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> titanOnly(player));
        UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> titanOnly(player));
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> titanOnly(player));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> titanOnly(player));
    }

    private static InteractionResult titanOnly(Player player) {
        return isShifted(player) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /** Gumagana sa server at client. */
    public static boolean isShifted(Player player) {
        TitanForm form = player.getAttached(FORM);
        return form != null && form.action() != TitanForm.Action.BITE;
    }

    /** Buhay ng titan; 0 kapag tao. */
    public static float health(ServerPlayer player) {
        Body body = BODIES.get(player.getUUID());
        return body == null ? 0 : body.health;
    }

    private static boolean canShift(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !isShifted(player) && SusanooEntity.of(player) == null
                && !MoonGodDreamEffects.isBound(player);
    }

    /** Kakagatin muna ang kamay; susunod ang kidlat. */
    public static boolean bite(ServerPlayer player) {
        if (!canShift(player) || player.hasAttached(FORM) || player.getCooldowns().isOnCooldown(new ItemStack(ModItems.SHIFTER_RING))) {
            return false;
        }
        if (findRoom(player) == null) {
            player.sendOverlayMessage(Component.translatable("message.animecraft.titan_no_room"));
            return false;
        }
        player.setAttached(FORM, new TitanForm(TitanForm.Action.BITE, player.level().getGameTime()));
        play(player, SoundEvents.PLAYER_HURT, 0.7F, 1.3F);
        return true;
    }

    /** Ang mismong pagbabago. False kapag walang lugar para sa 9 blocks na katawan. */
    public static boolean transform(ServerPlayer player) {
        if (!canShift(player)) {
            return false;
        }
        Vec3 room = findRoom(player);
        if (room == null) {
            player.sendOverlayMessage(Component.translatable("message.animecraft.titan_no_room"));
            return false;
        }
        ServerLevel level = player.level();
        player.stopRiding();
        player.stopUsingItem();
        clearLeaves(player, body(room));
        if (room.distanceToSqr(player.position()) > 1.0E-4) {
            player.teleportTo(room.x, room.y, room.z);
        }
        Body body = new Body(player);
        BODIES.put(player.getUUID(), body);
        body.bar.addPlayer(player);
        setAction(player, TitanForm.Action.RISE);
        grow(player, 0);
        modify(player, Attributes.STEP_HEIGHT, 1.9, AttributeModifier.Operation.ADD_VALUE);
        modify(player, Attributes.MOVEMENT_SPEED, 0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(player, Attributes.JUMP_STRENGTH, 0.4, AttributeModifier.Operation.ADD_VALUE);
        modify(player, Attributes.CAMERA_DISTANCE, -1, AttributeModifier.Operation.ADD_VALUE); // sumasabay na sa laki ang layo ng camera
        modify(player, Attributes.KNOCKBACK_RESISTANCE, 1, AttributeModifier.Operation.ADD_VALUE);

        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setVisualOnly(true); // para sa mata lang: walang sunog
            bolt.setPos(player.position());
            level.addFreshEntity(bolt);
        }
        play(player, SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6F);
        steam(player, 90, 0.25);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6, 3, 6),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator() && !GearServer.isOwn(player, entity))) {
            Vec3 away = near.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            near.push(away.x * 1.1, 0.45, away.z * 1.1);
        }
        return true;
    }

    /** Babalik sa pagiging tao; lalabas sa batok ng natutunaw na katawan. */
    public static boolean revert(ServerPlayer player) {
        if (!isShifted(player)) {
            return false;
        }
        leave(player, REVERT_COOLDOWN);
        return true;
    }

    private static void leave(ServerPlayer player, int cooldown) {
        steam(player, 160, 0.12);
        play(player, SoundEvents.FIRE_EXTINGUISH, 2, 0.5F);
        Vec3 nape = Titans.weakPoint(player, 1);
        clear(player);
        player.teleportTo(nape.x, nape.y - 0.9, nape.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, false));
        player.getCooldowns().addCooldown(new ItemStack(ModItems.SHIFTER_RING), cooldown);
    }

    /** Tinatanggal ang lahat ng bakas ng titan sa player. */
    private static void clear(ServerPlayer player) {
        Body body = BODIES.remove(player.getUUID());
        if (body != null) {
            body.bar.removeAllPlayers();
        }
        player.removeAttached(FORM);
        for (Holder<Attribute> attribute : List.of(Attributes.SCALE, Attributes.STEP_HEIGHT, Attributes.MOVEMENT_SPEED,
                Attributes.JUMP_STRENGTH, Attributes.CAMERA_DISTANCE, Attributes.KNOCKBACK_RESISTANCE)) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(MODIFIER);
            }
        }
        player.refreshDimensions();
    }

    private static void modify(ServerPlayer player, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, operation));
        }
    }

    private static void grow(ServerPlayer player, int age) {
        float t = Mth.clamp((age + 1F) / TitanForm.GROW_TICKS, 0, 1);
        modify(player, Attributes.SCALE, (SCALE - 1) * (1 - (1 - t) * (1 - t)), AttributeModifier.Operation.ADD_VALUE);
        player.refreshDimensions();
    }

    private static void setAction(ServerPlayer player, TitanForm.Action action) {
        player.setAttached(FORM, new TitanForm(action, player.level().getGameTime()));
    }

    // --- Lugar ---

    private static AABB body(Vec3 feet) {
        return new AABB(feet.x - WIDTH / 2, feet.y, feet.z - WIDTH / 2, feet.x + WIDTH / 2, feet.y + HEIGHT, feet.z + WIDTH / 2).deflate(1.0E-3);
    }

    /** Pinakamalapit na puwestong kasya ang titan: puwedeng umusog nang kaunti o tumuntong sa mas mataas na lupa. */
    private static Vec3 findRoom(ServerPlayer player) {
        for (int up = 0; up <= 2; up++) {
            for (double side : new double[]{0, 0.7, 1.4}) {
                for (int i = 0; i < (side == 0 ? 1 : 8); i++) {
                    double angle = i * Math.PI / 4;
                    Vec3 feet = player.position().add(Math.cos(angle) * side, up, Math.sin(angle) * side);
                    if (fits(player, body(feet))) {
                        return feet;
                    }
                }
            }
        }
        return null;
    }

    private static boolean fits(ServerPlayer player, AABB box) {
        ServerLevel level = player.level();
        for (BlockPos pos : BlockPos.betweenClosed(box)) {
            BlockState state = level.getBlockState(pos);
            if (!(state.is(BlockTags.LEAVES) && canBreak(player, level, pos, state))
                    && state.getCollisionShape(level, pos).toAabbs().stream().anyMatch(shape -> shape.move(pos).intersects(box))) {
                return false;
            }
        }
        return true;
    }

    private static boolean canBreak(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        // Negatibo ang hardness ng mga hindi nasisira (hal. bedrock).
        return !state.isAir() && player.mayBuild() && state.getDestroySpeed(level, pos) >= 0 && level.mayInteract(player, pos)
                && !MoonGodDreamEffects.isCage(level, pos);
    }

    private static void clearLeaves(ServerPlayer player, AABB box) {
        ServerLevel level = player.level();
        for (BlockPos pos : BlockPos.betweenClosed(box)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LEAVES) && canBreak(player, level, pos, state)) {
                level.destroyBlock(pos, false, player);
            }
        }
    }

    // --- Tama sa titan ---

    private static boolean absorb(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player) || !isShifted(player)) {
            return true;
        }
        Body body = BODIES.get(player.getUUID());
        if (body == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || player.getAbilities().invulnerable) {
            return true;
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            return false;
        }
        boolean nape = source.getDirectEntity() != null && hitsNape(player, source.getDirectEntity());
        float damage = amount * (nape ? NAPE_MULTIPLIER : HIDE_MULTIPLIER);
        if (body.age - body.hurtAge < HURT_COOLDOWN) { // gaya ng vanilla: ang sobra lang ang tatama
            float extra = damage - body.lastHurt;
            if (extra <= 0) {
                return false;
            }
            body.lastHurt = damage;
            damage = extra;
        } else {
            body.lastHurt = damage;
            body.hurtAge = body.age;
        }
        body.health -= damage;
        ServerLevel level = player.level();
        level.broadcastDamageEvent(player, source);
        play(player, SoundEvents.RAVAGER_HURT, 1.6F, 0.6F);
        if (nape) {
            Vec3 at = Titans.weakPoint(player, 1);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 24, 0.5, 0.4, 0.5, 0.4);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 20, 0.4, 0.3, 0.4, 0.12); // singaw ng sugat
        }
        if (body.health <= 0) {
            play(player, SoundEvents.RAVAGER_DEATH, 2, 0.5F);
            leave(player, BEATEN_COOLDOWN);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1, true, false));
        }
        return false;
    }

    /** Nasa likod at nasa itaas ang umatake (o ang palaso). */
    private static boolean hitsNape(ServerPlayer player, Entity attacker) {
        Vec3 offset = attacker.getBoundingBox().getCenter().subtract(player.position());
        Vec3 flat = new Vec3(offset.x, 0, offset.z).normalize();
        return flat.dot(Titans.facing(player, 1)) < -0.25 && offset.y > player.getBbHeight() * 0.55;
    }

    // --- Mga atake ---

    /** Suntok, o malakas na hampas ng tumigas na kamao. False kapag abala pa o hindi titan. */
    public static boolean attack(ServerPlayer player, boolean heavy) {
        Body body = BODIES.get(player.getUUID());
        if (body == null || !isShifted(player) || !player.isAlive() || MoonGodDreamEffects.isBound(player)
                || player.getAttached(FORM).action() != TitanForm.Action.IDLE || heavy && body.age < body.smashReady) {
            return false;
        }
        if (heavy) {
            body.smashReady = body.age + SMASH_COOLDOWN;
            setAction(player, TitanForm.Action.SMASH);
            play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.5F);
            play(player, SoundEvents.RAVAGER_ROAR, 1.6F, 0.6F);
        } else {
            setAction(player, body.leftNext ? TitanForm.Action.PUNCH_LEFT : TitanForm.Action.PUNCH_RIGHT);
            body.leftNext = !body.leftNext;
            play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.4F);
        }
        return true;
    }

    private static void strike(ServerPlayer player, boolean heavy) {
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        BlockHitResult wall = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 fist = wall.getLocation();
        double reach = heavy ? SMASH_RADIUS : FIST;
        AABB area = new AABB(eye, fist).inflate(reach);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity != player && entity.isAlive()
                && !entity.isSpectator() && !GearServer.isOwn(player, entity))) {
            AABB box = victim.getBoundingBox();
            boolean hit = box.inflate(FIST).clip(eye, fist).isPresent() || box.distanceToSqr(fist) <= reach * reach;
            if (hit && victim.hurtServer(level, level.damageSources().playerAttack(player), heavy ? SMASH_DAMAGE : PUNCH_DAMAGE)) {
                Vec3 push = victim.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(heavy ? 1.2 : 1.0);
                victim.push(push.x, heavy ? 0.7 : 0.35, push.z);
                Vec3 middle = box.getCenter();
                level.sendParticles(ParticleTypes.CRIT, middle.x, middle.y, middle.z, 24, 0.5, 0.6, 0.5, 0.5);
            }
        }
        if (wall.getType() != HitResult.Type.MISS) {
            BlockState state = level.getBlockState(wall.getBlockPos());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), fist.x, fist.y, fist.z,
                    heavy ? 160 : 50, heavy ? 2 : 0.8, 0.6, heavy ? 2 : 0.8, 0.25);
            crater(player, level, fist, heavy ? SMASH_CRATER : PUNCH_CRATER);
        }
        if (heavy) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()),
                    fist.x, fist.y, fist.z, 90, 1.2, 0.8, 1.2, 0.3); // basag na kristal ng kamao
            for (int i = 0; i < 40; i++) {
                double angle = i * Math.PI / 20;
                level.sendParticles(ParticleTypes.CLOUD, fist.x, fist.y + 0.3, fist.z, 0, Math.cos(angle), 0.05, Math.sin(angle), 0.7);
            }
            play(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, 0.6F);
            play(player, SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.8F);
        } else {
            level.sendParticles(ParticleTypes.EXPLOSION, fist.x, fist.y, fist.z, 1, 0, 0, 0, 0);
            play(player, SoundEvents.PLAYER_ATTACK_STRONG, 2, 0.5F);
            play(player, SoundEvents.MACE_SMASH_GROUND, 1.4F, 0.7F);
        }
    }

    private static void crater(ServerPlayer player, ServerLevel level, Vec3 center, double radius) {
        for (BlockPos pos : BlockPos.betweenClosed(new AABB(center, center).inflate(radius))) {
            BlockState state = level.getBlockState(pos);
            if (Vec3.atCenterOf(pos).distanceTo(center) <= radius && canBreak(player, level, pos, state)) {
                level.destroyBlock(pos, !player.isCreative(), player);
            }
        }
    }

    // --- Bawat tick ---

    private static void tick(MinecraftServer server) {
        for (Iterator<Body> bodies = BODIES.values().iterator(); bodies.hasNext(); ) { // umalis o nag-respawn
            Body body = bodies.next();
            if (server.getPlayerList().getPlayer(body.player.getUUID()) != body.player) {
                body.bar.removeAllPlayers();
                bodies.remove();
            }
        }
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            TitanForm form = player.getAttached(FORM);
            if (form == null) {
                continue;
            }
            long time = player.level().getGameTime() - form.since();
            Body body = BODIES.get(player.getUUID());
            if (!player.isAlive() || player.isSpectator() || body == null && form.action() != TitanForm.Action.BITE) {
                clear(player);
            } else if (body != null) {
                tickBody(player, body, form.action(), time);
            } else if (time >= TitanForm.BITE_TICKS) {
                player.removeAttached(FORM);
                transform(player);
            }
        }
    }

    private static void tickBody(ServerPlayer player, Body body, TitanForm.Action action, long time) {
        body.age++;
        if (body.age <= TitanForm.GROW_TICKS) {
            grow(player, body.age);
        }
        switch (action) {
            case RISE -> {
                if (time == 12) {
                    play(player, SoundEvents.WARDEN_ROAR, 2, 0.8F);
                    play(player, SoundEvents.RAVAGER_ROAR, 2, 0.5F);
                }
                if (time % 3 == 0) {
                    steam(player, 14, 0.06);
                }
                finish(player, time, TitanForm.RISE_TICKS);
            }
            case PUNCH_RIGHT, PUNCH_LEFT -> {
                if (time == TitanForm.PUNCH_STRIKE) {
                    strike(player, false);
                }
                finish(player, time, TitanForm.PUNCH_TICKS);
            }
            case SMASH -> {
                if (time == TitanForm.SMASH_STRIKE) {
                    strike(player, true);
                }
                finish(player, time, TitanForm.SMASH_TICKS);
            }
            default -> {
            }
        }
        if (body.age - body.hurtAge > HEAL_DELAY && body.health < MAX_HEALTH && body.age % 10 == 0) { // naghihilom, umuusok
            body.health = Math.min(MAX_HEALTH, body.health + 1);
            steam(player, 3, 0.03);
        }
        body.bar.setProgress(Mth.clamp(body.health / MAX_HEALTH, 0, 1));
        clearLeaves(player, player.getBoundingBox().inflate(0.4, 0, 0.4));
        walk(player, body);
        if (body.age >= body.squadAge) {
            body.squadAge = body.age + NEXT_SQUAD;
            sendSquad(player);
        }
    }

    private static void finish(ServerPlayer player, long time, int duration) {
        if (time >= duration) {
            setAction(player, TitanForm.Action.IDLE);
        }
    }

    /** Mabigat na yabag; natatapakan ang maliliit na kalaban. */
    private static void walk(ServerPlayer player, Body body) {
        Vec3 now = player.position();
        double moved = now.subtract(body.last).horizontalDistance();
        body.last = now;
        if (!player.onGround() || moved > 3) {
            return;
        }
        body.stride += moved;
        if (body.stride < 4) {
            return;
        }
        body.stride = 0;
        ServerLevel level = player.level();
        play(player, SoundEvents.WARDEN_STEP, 2, 0.5F);
        BlockState ground = player.getBlockStateOn();
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), now.x, now.y + 0.1, now.z, 30, 1.1, 0.1, 1.1, 0.1);
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(0.3, 0, 0.3),
                entity -> entity instanceof Enemy && entity.isAlive() && entity.getBbHeight() < 3 && entity.getY() < now.y + 1.5)) {
            victim.hurtServer(level, level.damageSources().playerAttack(player), 6);
        }
    }

    private static void steam(ServerPlayer player, int count, double speed) {
        double height = player.getBbHeight();
        player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + height / 2, player.getZ(),
                count, 0.7, height * 0.27, 0.7, speed);
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY() + player.getBbHeight() / 2, player.getZ(),
                sound, SoundSource.PLAYERS, volume, pitch);
    }

    // --- Sky Corps ---

    /** Ang catch: may squad na darating habang titan ka, hangga't kaunti pa ang mga sundalo sa paligid. */
    private static void sendSquad(ServerPlayer player) {
        ServerLevel level = player.level();
        if (!Titans.isPrey(player) || !level.getGameRules().get(GameRules.SPAWN_MOBS) || level.dimensionType().hasCeiling()
                || level.getEntitiesOfClass(SkyCorpsEntity.class, player.getBoundingBox().inflate(SQUAD_RANGE)).size() > SQUAD_SIZE) {
            return;
        }
        callSquad(player, 18, 28);
    }

    /** Lilitaw sa ibabaw ng lupa sa paligid ng titan; ibinabalik kung ilan ang nakahanap ng puwesto. */
    public static int callSquad(ServerPlayer player, double near, double far) {
        ServerLevel level = player.level();
        RandomSource random = player.getRandom();
        int count = 0;
        for (int tries = 0; tries < 24 && count < SQUAD_SIZE; tries++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = Mth.lerp(random.nextDouble(), near, far);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(player.getX() + Math.cos(angle) * distance, 0, player.getZ() + Math.sin(angle) * distance));
            if (Math.abs(pos.getY() - player.getY()) > 20 || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.getFluidState(pos).isEmpty()) {
                continue;
            }
            SkyCorpsEntity soldier = ModEntityTypes.SKY_CORPS.spawn(level, pos, EntitySpawnReason.REINFORCEMENT);
            if (soldier != null) {
                soldier.enlist();
                soldier.setTarget(player);
                count++;
            }
        }
        if (count > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 32, 1);
        }
        return count;
    }
}
