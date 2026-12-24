package com.leonard.animecraft.entity;

import com.leonard.animecraft.gear.GearServer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Isang bira ng Guild Mage o ng player na may amulet: lumilipad (apoy, yelo, hangin, tubig) o lumilitaw sa target (lupa, kidlat). */
public class MagicSpellEntity extends Entity {
    public static final int WINDUP = 12; // babala bago tumama ang lupa at kidlat
    public static final int IMPACT_TICKS = 12;
    private static final int FLIGHT_TICKS = 40;
    private static final double SPEED = 1.1;
    private static final double RADIUS = 1.8;
    private static final double AIM_RANGE = 28; // abot ng lupa at kidlat ng player
    private static final float GREAT_SIZE = 2.2F;
    private static final float GREAT_DAMAGE = 2.5F;

    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(MagicSpellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IMPACT = SynchedEntityData.defineId(MagicSpellEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> GREAT = SynchedEntityData.defineId(MagicSpellEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(MagicSpellEntity.class, EntityDataSerializers.INT);

    private LivingEntity caster;
    private LivingEntity target;
    private int time;
    private boolean hit;

    public MagicSpellEntity(EntityType<? extends MagicSpellEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public MagicSpellEntity(ServerLevel level, LivingEntity caster, LivingEntity target, MagicElement element, Vec3 from) {
        this(level, caster, element, false);
        this.target = target;
        if (element.strike) {
            setPos(ground(level, target));
        } else {
            setPos(from);
            setDeltaMovement(target.getBoundingBox().getCenter().subtract(from).normalize().scale(SPEED));
        }
        playSound(element.launchSound(), 1, 0.9F + random.nextFloat() * 0.2F);
    }

    /** Bira ng player: papunta sa tinitingnan niya, o lilitaw sa tinuturo niyang mob o lupa. */
    public MagicSpellEntity(ServerLevel level, Player caster, MagicElement element, boolean great) {
        this(level, (LivingEntity) caster, element, great);
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        if (element.strike) {
            setPos(pointed(level, caster, eye, look));
        } else {
            Vec3 palm = GuildMageEntity.circle(eye, look);
            HitResult wall = level.clip(new ClipContext(eye, palm, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            setPos(wall.getType() == HitResult.Type.MISS ? palm : eye); // nakadikit sa pader: hindi lalampas dito
            // Mababa ang palad kaysa mata: itutok sa tinatamaan ng crosshair para hindi sumablay.
            Vec3 aim = aim(level, caster, eye, look).subtract(position());
            setDeltaMovement((aim.dot(look) > 0.1 ? aim.normalize() : look).scale(SPEED));
        }
        playSound(element.launchSound(), great ? 1.6F : 1, great ? 0.7F : 0.9F + random.nextFloat() * 0.2F);
    }

    private MagicSpellEntity(ServerLevel level, LivingEntity caster, MagicElement element, boolean great) {
        this(ModEntityTypes.MAGIC_SPELL, level);
        this.caster = caster;
        entityData.set(ELEMENT, element.ordinal());
        entityData.set(GREAT, great);
        entityData.set(CASTER, caster.getId());
    }

    private EntityHitResult pointedMob(Player caster, Vec3 eye, Vec3 end) {
        return ProjectileUtil.getEntityHitResult(caster, eye, end, new AABB(eye, end).inflate(1),
                entity -> entity instanceof LivingEntity living && canHarm(living) && !entity.isSpectator(), eye.distanceToSqr(end));
    }

    private Vec3 aim(ServerLevel level, Player caster, Vec3 eye, Vec3 look) {
        Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(AIM_RANGE)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation();
        EntityHitResult mob = pointedMob(caster, eye, end);
        return mob == null ? end : mob.getLocation();
    }

    private Vec3 pointed(ServerLevel level, Player caster, Vec3 eye, Vec3 look) {
        Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(AIM_RANGE)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation();
        EntityHitResult mob = pointedMob(caster, eye, end);
        if (mob != null && mob.getEntity() instanceof LivingEntity living) {
            return ground(level, living);
        }
        Vec3 near = end.subtract(look.scale(0.1)); // labas ng pader, saka pababa sa lupa
        return level.clip(new ClipContext(near, near.subtract(0, AIM_RANGE, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation();
    }

    /** Sa lupa sa ilalim ng target; sa mismong target kung mataas ang lipad nito. */
    private static Vec3 ground(ServerLevel level, LivingEntity target) {
        Vec3 feet = target.position();
        HitResult below = level.clip(new ClipContext(feet.add(0, 0.1, 0), feet.subtract(0, 1.5, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
        return below.getType() == HitResult.Type.MISS ? feet : below.getLocation();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ELEMENT, 0);
        builder.define(IMPACT, false);
        builder.define(GREAT, false);
        builder.define(CASTER, -1);
    }

    public MagicElement element() {
        return MagicElement.values()[entityData.get(ELEMENT)];
    }

    /** Sukat ng dakilang salamangka kumpara sa karaniwan. */
    public float size() {
        return entityData.get(GREAT) ? GREAT_SIZE : 1;
    }

    /** Gumagana rin sa client. */
    public Entity caster() {
        return level().getEntity(entityData.get(CASTER));
    }

    public boolean isImpact() {
        return level().isClientSide() ? hit : entityData.get(IMPACT);
    }

    /** Ticks sa kasalukuyang yugto. */
    public float time(float partialTick) {
        return time + partialTick;
    }

    @Override
    public void tick() {
        baseTick();
        if (entityData.get(IMPACT) != hit) {
            hit = entityData.get(IMPACT);
            time = 0;
        }
        time++;
        if (hit) {
            if (time > IMPACT_TICKS && !level().isClientSide()) {
                discard();
            }
            return;
        }
        if (!(level() instanceof ServerLevel level)) {
            setPos(position().add(getDeltaMovement()));
            return;
        }
        if (element().strike) {
            if (time >= WINDUP) {
                impact(level);
            }
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean body = !level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.4 * size()), this::canHarm).isEmpty();
        setPos(wall.getLocation());
        level.sendParticles(element().particle(), getX(), getY(), getZ(), element() == MagicElement.WIND ? 0 : (int) (2 * size() * size()), 0.1 * size(), 0.1 * size(), 0.1 * size(), 0.01);
        if (body || wall.getType() != HitResult.Type.MISS || time >= FLIGHT_TICKS) {
            impact(level);
        }
    }

    /** Mage: ang target at mga halimaw lang. Player: lahat maliban sa kanya at sa mga alaga at clone niya. */
    private boolean canHarm(LivingEntity victim) {
        if (caster instanceof Player player) {
            return victim != player && victim.isAlive() && !victim.isSpectator() && !GearServer.isOwn(player, victim)
                    && !(victim instanceof Player other && !player.canHarmPlayer(other));
        }
        return victim != caster && victim.isAlive()
                && (victim == target || victim instanceof Enemy && !(victim instanceof Creeper));
    }

    private void impact(ServerLevel level) {
        MagicElement element = element();
        entityData.set(IMPACT, true);
        setDeltaMovement(Vec3.ZERO);
        needsSync = true;
        Vec3 center = position();
        boolean great = entityData.get(GREAT);
        DamageSource source = damageSources().indirectMagic(this, caster);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(RADIUS * size()).expandTowards(0, element.strike ? 2 : 0, 0), this::canHarm)) {
            if (victim.hurtServer(level, source, element.damage * (great ? GREAT_DAMAGE : 1)) || !(caster instanceof Player)) {
                affect(element, victim);
            }
        }
        level.sendParticles(element.particle(), center.x, center.y + 0.3, center.z, great ? 160 : 40, 0.6 * size(), 0.5 * size(), 0.6 * size(), 0.15);
        playSound(element.hitSound(), great ? 2.5F : 1.3F, (great ? 0.6F : 0.9F) + random.nextFloat() * 0.2F);
    }

    private void affect(MagicElement element, LivingEntity victim) {
        Vec3 away = caster == null ? Vec3.ZERO : victim.position().subtract(caster.position()).multiply(1, 0, 1).normalize();
        switch (element) {
            case FIRE -> victim.igniteForSeconds(4);
            case ICE -> {
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3), caster);
                victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 200));
            }
            case WIND -> launch(victim, away.scale(1.1).add(0, 0.5, 0));
            case WATER -> {
                victim.clearFire();
                launch(victim, away.scale(0.7).add(0, 0.15, 0));
            }
            case EARTH -> launch(victim, new Vec3(0, 0.75, 0));
            case LIGHTNING -> victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 5), caster); // nangingisay
        }
    }

    private static void launch(LivingEntity victim, Vec3 push) {
        victim.push(push.x, push.y, push.z);
        victim.needsSync = true;
        victim.syncVelocity = true; // para makarating din sa mismong player
    }

    /** Laki ng entity ang batayan ng vanilla, hindi ng effect. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
