package com.leonard.animecraft.jutsu;

import com.leonard.animecraft.entity.ShadowCloneEntity;
import com.leonard.animecraft.entity.WindBladeBombEntity;
import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.item.MoonGodDreamEffects;
import com.leonard.animecraft.jutsu.JutsuFxPayload.Phase;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Takbo ng Rasengan, Chidori at Rasenshuriken: ipon, sugod, tama. Server ang may-ari ng lahat ng tama. */
public final class JutsuServer {
    private static final double FX_RANGE = 96;
    private static final List<Cast> CASTS = new ArrayList<>();

    private JutsuServer() {
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(JutsuFxPayload.TYPE, JutsuFxPayload.STREAM_CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(CASTS).forEach(cast -> {
            if (!cast.tick()) {
                CASTS.remove(cast);
                cast.fx(Phase.END, cast.caster.position());
            }
        }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                CASTS.removeIf(cast -> cast.owner == handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CASTS.clear());
    }

    public static boolean isCasting(LivingEntity caster) {
        return CASTS.stream().anyMatch(cast -> cast.caster == caster);
    }

    static boolean cast(ServerPlayer player, InteractionHand hand, Jutsu jutsu, int windup) {
        if (!SwordServer.canAct(player)) { // kasama rito ang isCasting
            return false;
        }
        start(player, player, hand, jutsu, windup);
        return true;
    }

    /** Jutsu ng clone; sa may-ari pa rin ang tama. */
    public static void cast(ShadowCloneEntity clone, ServerPlayer owner, Jutsu jutsu) {
        if (!isCasting(clone)) {
            start(owner, clone, InteractionHand.MAIN_HAND, jutsu, jutsu.windup);
        }
    }

    private static void start(ServerPlayer owner, LivingEntity caster, InteractionHand hand, Jutsu jutsu, int windup) {
        Cast cast = switch (jutsu) {
            case RASENGAN -> new Rasengan(owner, caster, hand, windup);
            case CHIDORI -> new Chidori(owner, caster, hand, windup);
            case RASENSHURIKEN -> new Rasenshuriken(owner, caster, hand, windup);
        };
        CASTS.add(cast);
        cast.fx(Phase.CHARGE, caster.position());
    }

    /** Hindi nasasaktan o natutulak ng pagsabog ang may-ari at ang mga kakampi niya. */
    public static ExplosionDamageCalculator sparing(ServerPlayer owner) {
        return new ExplosionDamageCalculator() {
            private boolean friendly(Entity entity) {
                return entity == owner || entity instanceof LivingEntity living && GearServer.isOwn(owner, living);
            }

            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                return !friendly(entity) && super.shouldDamageEntity(explosion, entity);
            }

            @Override
            public float getKnockbackMultiplier(Entity entity) {
                return friendly(entity) ? 0 : super.getKnockbackMultiplier(entity);
            }
        };
    }

    private abstract static class Cast {
        /** May-ari ng tama: siya mismo ang caster, o ang pinagmulan ng clone. */
        final ServerPlayer owner;
        final LivingEntity caster;
        final ServerLevel level;
        final InteractionHand hand;
        final ItemStack stack;
        final Jutsu jutsu;
        final int windup;
        Vec3 look = Vec3.ZERO;
        private int time;

        private Cast(ServerPlayer owner, LivingEntity caster, InteractionHand hand, Jutsu jutsu, int windup) {
            this.owner = owner;
            this.caster = caster;
            this.level = owner.level();
            this.hand = hand;
            this.stack = caster.getItemInHand(hand).copy();
            this.jutsu = jutsu;
            this.windup = windup;
        }

        private boolean tick() {
            if (!caster.isAlive() || caster.isRemoved() || caster.isSpectator() || caster.level() != level
                    || MoonGodDreamEffects.isBound(caster)) {
                return false;
            }
            int since = time++ - windup;
            if (since < 0) {
                if (caster instanceof ShadowCloneEntity clone ? !clone.aimJutsu() : !caster.getItemInHand(hand).is(stack.getItem())) {
                    return false; // binitawan, o wala nang kalaban, bago mabuo
                }
                chargeSound(time);
                return true;
            }
            if (since == 0) {
                look = caster.getLookAngle();
                fx(Phase.RUSH, caster.position());
                release();
            }
            return act(since);
        }

        abstract void chargeSound(int time);

        abstract void release();

        /** @param since ticks mula nang bitawan; false kapag tapos na */
        abstract boolean act(int since);

        void fx(Phase phase, Vec3 pos) {
            JutsuFxPayload payload = new JutsuFxPayload(caster.getId(), jutsu.ordinal(), phase.ordinal(),
                    hand == InteractionHand.OFF_HAND, windup, pos, caster.getYRot(), caster.getXRot());
            for (ServerPlayer viewer : PlayerLookup.around(level, caster.position(), FX_RANGE)) {
                if (ServerPlayNetworking.canSend(viewer, JutsuFxPayload.TYPE)) {
                    ServerPlayNetworking.send(viewer, payload);
                }
            }
        }

        boolean hurt(LivingEntity victim, float damage) {
            ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
            return victim.hurtServer(level, level.damageSources().playerAttack(owner), damage);
        }

        /** Hanggang 20 ang clone, kaya hindi sila nakakasira ng block. */
        boolean breaksBlocks() {
            return caster == owner;
        }

        /** Client ang nagpapagalaw sa player (JutsuVfx); ang clone ay dito. */
        void move(Vec3 speed) {
            if (caster != owner) {
                caster.setDeltaMovement(speed);
                caster.needsSync = true;
            }
        }

        void rush(double speed) {
            move(caster.horizontalCollision ? look.scale(speed).add(0, 0.5, 0) : look.scale(speed));
        }

        Vec3 chest() {
            return caster.getEyePosition().subtract(0, 0.35, 0);
        }

        List<LivingEntity> touching(Vec3 from, Vec3 to, double radius) {
            return SwordServer.targets(owner, new AABB(from, to).inflate(radius + 1), victim -> {
                AABB box = victim.getBoundingBox().inflate(radius);
                return (box.contains(from) || box.contains(to) || box.clip(from, to).isPresent()) && caster.hasLineOfSight(victim);
            });
        }
    }

    /** Sugod hanggang may tamaan, ididikdik habang nakadikit, saka sasabog at itatapon ang tinamaan. */
    private static final class Rasengan extends Cast {
        private static final double REACH = 1.7;
        private static final double RADIUS = 0.6;
        private static final float GRIND_DAMAGE = 3;
        private static final float EXPLOSION_POWER = 3;
        private static final float BLAST_DAMAGE = 14;

        private Vec3 contact;
        private LivingEntity victim;
        private int grind;

        private Rasengan(ServerPlayer owner, LivingEntity caster, InteractionHand hand, int windup) {
            super(owner, caster, hand, Jutsu.RASENGAN, windup);
        }

        @Override
        void chargeSound(int time) {
            if (time % 4 == 1) {
                SwordServer.play(caster, SoundEvents.BREEZE_WHIRL, 0.6F, 1.1F + time * 0.04F);
            }
        }

        @Override
        void release() {
            SwordServer.play(caster, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7F, 1.3F);
        }

        @Override
        boolean act(int since) {
            caster.resetFallDistance();
            if (contact != null) {
                return grind();
            }
            Vec3 from = chest();
            Vec3 to = from.add(look.scale(REACH));
            victim = touching(from, to, RADIUS).stream()
                    .min(Comparator.comparingDouble(caster::distanceToSqr)).orElse(null);
            BlockHitResult block = SwordServer.clip(caster, from, to);
            if (victim != null) {
                contact = SwordServer.center(victim);
            } else if (block.getType() != HitResult.Type.MISS) {
                contact = block.getLocation();
            } else if (since >= Jutsu.RASENGAN_RUSH) {
                blast(to); // walang tinamaan: kusang puputok sa harap
                return false;
            } else {
                rush(Jutsu.RASENGAN_SPEED);
                return true;
            }
            // Sa pagitan ng palad at ng katawan nakalapat ang bola.
            fx(Phase.GRIND, victim == null ? contact
                    : contact.subtract(look.scale(victim.getBbWidth() / 2)));
            SwordServer.playAt(caster, contact, SoundEvents.MACE_SMASH_AIR, 1.0F, 1.4F);
            return grind();
        }

        private boolean grind() {
            move(Vec3.ZERO);
            if (victim != null && victim.isAlive() && victim.level() == level) {
                contact = SwordServer.center(victim);
                victim.setDeltaMovement(Vec3.ZERO); // nakabaon, hindi makaalis
                victim.needsSync = true;
                victim.syncVelocity = true; // para makarating din sa mismong caster
                if (grind % 3 == 0) {
                    hurt(victim, GRIND_DAMAGE);
                }
            }
            if (grind % 2 == 0) {
                SwordServer.playAt(caster, contact, SoundEvents.BREEZE_WHIRL, 0.8F, 1.3F + grind * 0.06F);
            }
            if (++grind < Jutsu.RASENGAN_GRIND) {
                return true;
            }
            blast(contact.subtract(look.scale(0.3)));
            return false;
        }

        private void blast(Vec3 point) {
            fx(Phase.BLAST, point);
            move(new Vec3(look.x * -0.6, 0.25, look.z * -0.6)); // urong mula sa pagsabog
            List<LivingEntity> victims = SwordServer.targets(owner, new AABB(point, point).inflate(EXPLOSION_POWER), entity -> true);
            victims.forEach(entity -> ((DamageCooldownAccessor) entity).animecraft$setDamageCooldown(0));
            // Hangin sa halip na usok ng TNT: nasa harap mismo ng mata ang pagsabog.
            level.explode(caster, null, sparing(owner), point.x, point.y, point.z, EXPLOSION_POWER, false,
                    breaksBlocks() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE,
                    ParticleTypes.CLOUD, ParticleTypes.CLOUD, WeightedList.of(), SoundEvents.GENERIC_EXPLODE);
            victims.forEach(entity -> entity.hurtServer(level, level.damageSources().playerAttack(owner), BLAST_DAMAGE));
            if (victim != null) {
                victim.setDeltaMovement(look.x * 2.2, Math.max(0.5, look.y * 2.2), look.z * 2.2);
                victim.needsSync = true;
                victim.syncVelocity = true; // para makarating din sa mismong caster
            }
            SwordServer.playAt(caster, point, SoundEvents.WIND_CHARGE_BURST.value(), 1.5F, 0.7F);
        }
    }

    /** Mabilis na sugod na tumatagos sa mga mob; paralisado sila, saka puputok ang naiwang kidlat. */
    private static final class Chidori extends Cast {
        private static final double REACH = 1.8;
        private static final double RADIUS = 1.0;
        private static final float THRUST_DAMAGE = 12;
        private static final float BURST_DAMAGE = 8;
        private static final int BURST_DELAY = 6;

        private final Set<LivingEntity> pierced = new LinkedHashSet<>();
        private Vec3 last = Vec3.ZERO;
        private int stopped = -1;

        private Chidori(ServerPlayer owner, LivingEntity caster, InteractionHand hand, int windup) {
            super(owner, caster, hand, Jutsu.CHIDORI, windup);
        }

        /** Huni ng sanlibong ibon. */
        @Override
        void chargeSound(int time) {
            if (time % 2 == 1) {
                SwordServer.play(caster, SoundEvents.BAT_AMBIENT, 0.45F, 1.7F + caster.getRandom().nextFloat() * 0.3F);
            }
            if (time % 4 == 1) {
                SwordServer.play(caster, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.2F, 1.9F);
            }
        }

        @Override
        void release() {
            last = chest();
            SwordServer.play(caster, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.5F);
            SwordServer.play(caster, SoundEvents.TRIDENT_RIPTIDE_2.value(), 0.6F, 1.6F);
        }

        @Override
        boolean act(int since) {
            if (stopped < 0) {
                caster.resetFallDistance();
                chargeSound(since);
                boolean wall = pierce();
                if (!wall && since < Jutsu.CHIDORI_RUSH) {
                    rush(Jutsu.CHIDORI_SPEED);
                    return true;
                }
                stopped = since;
                move(look.scale(0.25)); // preno
                fx(Phase.END, caster.position());
            }
            return since < stopped + BURST_DELAY || burst();
        }

        /** True kapag may pader na tinamaan; isang block ang nababasag. */
        private boolean pierce() {
            Vec3 from = last;
            last = chest();
            Vec3 tip = last.add(look.scale(REACH));
            for (LivingEntity victim : touching(from, tip, RADIUS)) {
                if (pierced.add(victim)) {
                    hurt(victim, THRUST_DAMAGE);
                    victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 5), caster);
                    fx(Phase.STRIKE, SwordServer.center(victim));
                    SwordServer.playAt(caster, SwordServer.center(victim), SoundEvents.TRIDENT_HIT, 1.0F, 1.3F);
                }
            }
            BlockHitResult wall = SwordServer.clip(caster, last, tip);
            if (wall.getType() == HitResult.Type.MISS) {
                return false;
            }
            BlockPos pos = wall.getBlockPos();
            if (breaksBlocks() && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0) { // hindi kasama ang bedrock
                level.destroyBlock(pos, true, caster);
            }
            fx(Phase.STRIKE, wall.getLocation());
            return true;
        }

        private boolean burst() {
            for (LivingEntity victim : pierced) {
                if (victim.isAlive() && victim.level() == level) {
                    hurt(victim, BURST_DAMAGE);
                    fx(Phase.STRIKE, SwordServer.center(victim));
                }
            }
            if (!pierced.isEmpty()) {
                SwordServer.playAt(caster, SwordServer.center(pierced.iterator().next()),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F, 1.8F);
            }
            return false;
        }
    }

    /** Itataas, saka ihahagis; ang entity na ang bahala sa lipad at sa bolang hangin. */
    private static final class Rasenshuriken extends Cast {
        private static final float SPEED = 1.6F;

        private Rasenshuriken(ServerPlayer owner, LivingEntity caster, InteractionHand hand, int windup) {
            super(owner, caster, hand, Jutsu.RASENSHURIKEN, windup);
        }

        @Override
        void chargeSound(int time) {
            if (time % 4 == 1) {
                SwordServer.play(caster, SoundEvents.BREEZE_WHIRL, 0.7F, 0.9F + time * 0.045F);
            }
            if (time == windup / 2) {
                SwordServer.play(caster, SoundEvents.BREEZE_INHALE, 1.0F, 1.4F); // paglabas ng mga talim
            }
        }

        @Override
        void release() {
            WindBladeBombEntity bomb = new WindBladeBombEntity(level, owner,
                    breaksBlocks() ? stack.copyWithCount(1) : new ItemStack(ModItems.WIND_BLADE_BOMB), breaksBlocks());
            Vec3 start = caster.getEyePosition().add(look.scale(0.6)).subtract(0, 0.1, 0);
            bomb.setPos(start.x, start.y, start.z);
            bomb.shoot(look.x, look.y, look.z, SPEED, 0);
            level.addFreshEntity(bomb);
            SwordServer.play(caster, SoundEvents.BREEZE_SHOOT, 1.2F, 0.8F);
            SwordServer.play(caster, SoundEvents.TRIDENT_THROW.value(), 1.0F, 0.7F);
        }

        @Override
        boolean act(int since) {
            return false;
        }
    }
}
