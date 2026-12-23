package com.leonard.animecraft.client.jutsu;

import com.leonard.animecraft.client.sword.SwordPose;
import com.leonard.animecraft.jutsu.Jutsu;
import com.leonard.animecraft.jutsu.JutsuFxPayload;
import com.leonard.animecraft.jutsu.JutsuFxPayload.Phase;
import com.leonard.animecraft.jutsu.JutsuItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client na bahagi ng mga teknik: pose, chakra sa palad, sugod ng sariling player, bakas at pagsabog. */
public final class JutsuVfx {
    /** Chakra na iguguhit sa isang kamay. */
    public record Hand(Jutsu jutsu, float grow, float time) {
    }

    /** Galaw ng kamay sa first person (+X ang palabas), at kung umiikot ang kabilang palad sa ibabaw ng bola. */
    public record View(float x, float y, float z, boolean swirl) {
        private static final View REST = new View(0, 0, 0, false);

        private View toward(View other, float t) {
            return new View(Mth.lerp(t, x, other.x), Mth.lerp(t, y, other.y), Mth.lerp(t, z, other.z), other.swirl);
        }
    }

    public static final RenderStateDataKey<Hand> RIGHT = RenderStateDataKey.create(() -> "animecraft jutsu right hand");
    public static final RenderStateDataKey<Hand> LEFT = RenderStateDataKey.create(() -> "animecraft jutsu left hand");

    private static final float IDLE = 0.32F;
    private static final int RELEASE_TICKS = 9; // tagal ng pose pagkatapos bumitaw
    private static final int TIMEOUT = 60;

    private static final class Cast {
        private final Jutsu jutsu;
        private final boolean offHand;
        private final int windup;
        private final List<Vec3> trail = new ArrayList<>();
        private Phase phase = Phase.CHARGE;
        private int age;
        private Vec3 pos = Vec3.ZERO;
        private Vec3 forward = Vec3.ZERO;
        private boolean struck;

        private Cast(JutsuFxPayload payload) {
            jutsu = payload.jutsu();
            offHand = payload.offHand();
            windup = payload.windup();
        }

        private void enter(JutsuFxPayload payload) {
            phase = payload.phase();
            age = 0;
            pos = payload.pos();
        }

        private boolean over() {
            return age > TIMEOUT || (phase == Phase.BLAST || phase == Phase.END) && age > RELEASE_TICKS;
        }

        /** Totoong kontak o sugod pa: nasa kamay pa ang chakra. */
        private boolean held() {
            return phase == Phase.CHARGE || phase == Phase.RUSH && jutsu != Jutsu.RASENSHURIKEN;
        }
    }

    private static final class Burst {
        private final Jutsu jutsu;
        private final Vec3 pos;
        private final float yaw;
        private final float pitch;
        private final long seed;
        private int age;

        private Burst(JutsuFxPayload payload, long seed) {
            jutsu = payload.jutsu();
            pos = payload.pos();
            yaw = payload.yaw();
            pitch = payload.pitch();
            this.seed = seed;
        }
    }

    private static final Map<Integer, Cast> CASTS = new HashMap<>();
    private static final List<Burst> BURSTS = new ArrayList<>();

    private JutsuVfx() {
    }

    public static void initialize() {
        ClientPlayNetworking.registerGlobalReceiver(JutsuFxPayload.TYPE, (payload, context) ->
                receive(payload, context.client().level));
        ClientTickEvents.START_CLIENT_TICK.register(JutsuVfx::movePlayer);
        ClientTickEvents.END_CLIENT_TICK.register(JutsuVfx::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(JutsuVfx::render);
    }

    private static void receive(JutsuFxPayload payload, ClientLevel level) {
        Phase phase = payload.phase();
        if (phase == Phase.CHARGE) {
            CASTS.put(payload.entityId(), new Cast(payload));
            return;
        }
        if (phase == Phase.BLAST || phase == Phase.STRIKE) {
            Burst burst = new Burst(payload, level.getRandom().nextLong());
            BURSTS.add(burst);
            burstParticles(level, burst);
        }
        Cast cast = CASTS.get(payload.entityId());
        if (cast == null) {
            return;
        }
        if (phase == Phase.STRIKE) {
            cast.struck = true;
        } else if (phase != Phase.END || cast.phase == Phase.CHARGE || cast.phase == Phase.RUSH) {
            if (phase == Phase.RUSH) {
                cast.forward = Vec3.directionFromRotation(payload.pitch(), payload.yaw());
            }
            cast.enter(payload);
        }
    }

    /** Client ang may kontrol sa posisyon ng sariling player, kaya dito ang sugod. */
    private static void movePlayer(Minecraft client) {
        if (client.player == null || client.isPaused() || client.player.isPassenger()) {
            return;
        }
        Cast cast = CASTS.get(client.player.getId());
        if (cast == null || cast.jutsu == Jutsu.RASENSHURIKEN) {
            return;
        }
        boolean chidori = cast.jutsu == Jutsu.CHIDORI;
        if (cast.phase == Phase.RUSH && cast.age <= (chidori ? Jutsu.CHIDORI_RUSH : Jutsu.RASENGAN_RUSH)) {
            Vec3 speed = cast.forward.scale(chidori ? Jutsu.CHIDORI_SPEED : Jutsu.RASENGAN_SPEED);
            // Lulundag sa isang block na harang para hindi maputol ang sugod sa hindi pantay na lupa.
            client.player.setDeltaMovement(client.player.horizontalCollision ? speed.add(0, 0.5, 0) : speed);
        } else if (cast.phase == Phase.GRIND) {
            client.player.setDeltaMovement(Vec3.ZERO);
        } else if (cast.phase == Phase.BLAST && cast.age == 0) {
            client.player.setDeltaMovement(cast.forward.x * -0.6, 0.25, cast.forward.z * -0.6); // urong mula sa pagsabog
        } else if (cast.phase == Phase.END && cast.age == 0 && cast.forward != Vec3.ZERO) {
            client.player.setDeltaMovement(cast.forward.scale(0.25)); // preno
        }
    }

    private static void tick(Minecraft client) {
        if (client.level == null) {
            CASTS.clear();
            BURSTS.clear();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        CASTS.forEach((id, cast) -> {
            Entity entity = client.level.getEntity(id);
            if (entity != null) {
                if (cast.phase == Phase.RUSH && cast.jutsu != Jutsu.RASENSHURIKEN) {
                    cast.trail.add(entity.position().add(0, entity.getBbHeight() * 0.45, 0));
                }
                castParticles(client.level, cast, entity);
            }
            cast.age++;
        });
        CASTS.values().removeIf(Cast::over);
        BURSTS.forEach(burst -> burst.age++);
        BURSTS.removeIf(burst -> burst.age > 14);
    }

    // --- Kamay at pose ---

    /** Chakra sa kamay ng player; null kapag hindi teknik ang hawak o nabitawan na. */
    public static Hand hand(Player player, InteractionHand hand, float partialTick) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof JutsuItem item)) {
            return null;
        }
        float time = player.tickCount + partialTick;
        Cast cast = CASTS.get(player.getId());
        if (cast != null && cast.offHand == (hand == InteractionHand.OFF_HAND)) {
            return new Hand(item.jutsu(), grow(cast, partialTick), time);
        }
        // Muling naiipon habang nauubos ang cooldown.
        return new Hand(item.jutsu(), IDLE * (1 - player.getCooldowns().getCooldownPercent(stack, partialTick)), time);
    }

    private static float grow(Cast cast, float partialTick) {
        return !cast.held() ? 0 : cast.phase == Phase.RUSH ? 1
                : Mth.lerp(JutsuShapes.ease((cast.age + partialTick) / cast.windup), IDLE, 1);
    }

    /** Chakra ng clone: lumilitaw lang habang ginagamit ang teknik; walang item sa kamay nito. */
    public static Hand castingHand(LivingEntity caster, HumanoidArm arm, float partialTick) {
        Cast cast = CASTS.get(caster.getId());
        return cast == null || cast.offHand == (arm == caster.getMainArm()) ? null
                : new Hand(cast.jutsu, grow(cast, partialTick), caster.tickCount + partialTick);
    }

    public static Hand hand(Player player, HumanoidArm arm, float partialTick) {
        return hand(player, arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, partialTick);
    }

    public static View view(Player player, InteractionHand hand, float partialTick) {
        Cast cast = CASTS.get(player.getId());
        if (cast == null || cast.offHand != (hand == InteractionHand.OFF_HAND)) {
            return View.REST;
        }
        float time = cast.age + partialTick;
        View charge = switch (cast.jutsu) {
            case RASENGAN -> new View(-0.3F, 0.12F, -0.15F, true);
            case CHIDORI -> new View(-0.22F, -0.05F, 0.05F, false);
            case RASENSHURIKEN -> new View(-0.12F, 0.42F, -0.25F, false);
        };
        View thrust = new View(-0.38F, 0.2F, -0.45F, false);
        return switch (cast.phase) {
            case CHARGE -> View.REST.toward(charge, JutsuShapes.ease(time / 5));
            case RUSH -> cast.jutsu == Jutsu.RASENSHURIKEN ? charge.toward(thrust, JutsuShapes.ease(time / 2))
                    : charge.toward(cast.struck ? thrust : new View(0.02F, 0.05F, 0.1F, false), JutsuShapes.ease(time / 3));
            case GRIND -> thrust;
            default -> (cast.forward == Vec3.ZERO ? charge : thrust).toward(View.REST, JutsuShapes.ease(time / RELEASE_TICKS));
        };
    }

    public static SwordPose pose(LivingEntity player, float partialTick) {
        Cast cast = CASTS.get(player.getId());
        if (cast == null) {
            return SwordPose.NONE;
        }
        float time = cast.age + partialTick;
        SwordPose pose = switch (cast.phase) {
            case CHARGE -> charging(cast.jutsu, time);
            case RUSH -> switch (cast.jutsu) {
                case RASENGAN -> new SwordPose(1, 0.75F, 0.25F, -0.6F, 0.1F, 28, 0); // nakahabol ang bola sa likod
                case CHIDORI -> cast.struck ? thrust(1) : new SwordPose(1, 0.95F, 0.3F, 0.7F, -0.3F, 38, 0);
                case RASENSHURIKEN -> thrown(time);
            };
            case GRIND -> thrust(1);
            default -> cast.forward == Vec3.ZERO ? SwordPose.NONE : cast.jutsu == Jutsu.RASENSHURIKEN ? thrown(time + 1)
                    : thrust(1 - JutsuShapes.ease((time - 3) / (RELEASE_TICKS - 3)));
        };
        boolean left = cast.offHand == (player.getMainArm() == HumanoidArm.RIGHT);
        return left ? new SwordPose(pose.amount(), pose.leftX(), -pose.leftZ(), pose.rightX(), -pose.rightZ(), pose.lean(), pose.spin()) : pose;
    }

    private static SwordPose charging(Jutsu jutsu, float time) {
        float t = JutsuShapes.ease(time / 4);
        return switch (jutsu) {
            // Paikot sa ibabaw ng bola ang kaliwang palad.
            case RASENGAN -> new SwordPose(t, -1.0F, -0.25F, -1.15F + Mth.sin(time * 1.3F) * 0.2F, 0.5F + Mth.cos(time * 1.3F) * 0.25F, 8 * t, 0);
            // Nakayuko, hawak ng kaliwa ang kanang braso.
            case CHIDORI -> new SwordPose(t, -0.45F, -0.1F, -0.75F, 0.55F, 24 * t, 0);
            case RASENSHURIKEN -> new SwordPose(t, -3.05F, 0.05F, -0.2F, -0.3F, -6 * t, 0);
        };
    }

    private static SwordPose thrust(float amount) {
        return new SwordPose(amount, -1.55F, -0.05F, 0.7F, -0.3F, 22 * amount, 0);
    }

    private static SwordPose thrown(float time) {
        float fade = 1 - JutsuShapes.ease((time - 5) / 5);
        return new SwordPose(fade, Mth.lerp(JutsuShapes.ease(time / 2.5F), -3.05F, -0.7F), -0.2F, 0.5F, -0.3F,
                24 * JutsuShapes.ease(time / 2.5F) * fade, 0);
    }

    // --- Particles ---

    private static void castParticles(ClientLevel level, Cast cast, Entity entity) {
        RandomSource random = level.getRandom();
        Vec3 feet = entity.position();
        if (cast.phase == Phase.CHARGE) {
            ParticleOptions dust = new DustParticleOptions(JutsuShapes.dust(cast.jutsu), 0.7F);
            boolean wind = cast.jutsu == Jutsu.RASENSHURIKEN;
            for (int i = 0; i < 3; i++) { // hinihigop mula sa paligid, malayo sa mata
                double angle = random.nextDouble() * Math.PI * 2;
                Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(1.5 + random.nextDouble());
                Vec3 from = feet.add(out).add(0, wind ? 0.1 : 0.4 + random.nextDouble() * 0.5, 0);
                spawn(level, wind ? ParticleTypes.CLOUD : cast.jutsu == Jutsu.CHIDORI ? ParticleTypes.ELECTRIC_SPARK : dust,
                        from, out.scale(wind ? 0.06 : -0.08));
            }
        } else if (cast.phase == Phase.RUSH && cast.jutsu != Jutsu.RASENSHURIKEN) {
            BlockState ground = level.getBlockState(entity.getOnPos());
            for (int i = 0; i < 6 && !ground.isAir(); i++) { // inuukit ang lupa sa dinaraanan
                spawn(level, new BlockParticleOption(ParticleTypes.BLOCK, ground), feet.add(random.nextGaussian() * 0.3, 0.1, random.nextGaussian() * 0.3),
                        cast.forward.scale(-0.2).add(0, 0.25, 0));
            }
            if (cast.jutsu == Jutsu.CHIDORI) {
                for (int i = 0; i < 4; i++) {
                    spawn(level, ParticleTypes.ELECTRIC_SPARK, feet.add(random.nextGaussian() * 0.4, 0.2 + random.nextDouble() * 0.6, random.nextGaussian() * 0.4), Vec3.ZERO);
                }
            }
        } else if (cast.phase == Phase.GRIND) {
            for (int i = 0; i < 6; i++) {
                double angle = cast.age * 0.9 + i * Math.PI / 3;
                Vec3 side = new Vec3(-cast.forward.z, 0, cast.forward.x).normalize();
                Vec3 out = side.scale(Math.cos(angle)).add(0, Math.sin(angle), 0);
                spawn(level, i % 2 == 0 ? new DustParticleOptions(0xC8F0FF, 0.8F) : ParticleTypes.CRIT, cast.pos.add(out.scale(0.7)), out.scale(0.35));
            }
        }
    }

    private static void burstParticles(ClientLevel level, Burst burst) {
        RandomSource random = level.getRandom();
        boolean lightning = burst.jutsu == Jutsu.CHIDORI;
        Vec3 forward = lightning ? Vec3.ZERO : Vec3.directionFromRotation(burst.pitch, burst.yaw); // palayo sa naghagis
        for (int i = 0; i < (lightning ? 25 : 50); i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(lightning ? 0.3 : 0.22);
            spawn(level, lightning ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CLOUD, burst.pos.add(out).add(forward.scale(2)), out.add(forward.scale(0.5)));
        }
    }

    private static void spawn(ClientLevel level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    // --- Pagguhit ---

    public static void submitHand(SubmitNodeCollector out, PoseStack poseStack, Hand hand) {
        if (hand.grow() > 0.02F) {
            poseStack.pushPose();
            if (hand.jutsu() == Jutsu.RASENSHURIKEN) {
                poseStack.rotate(Axis.XP.rotationDegrees(24)); // nakahilig para kita ang apat na talim
            }
            out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                    JutsuShapes.inHand(pose, buffer, hand.jutsu(), hand.grow(), hand.time()));
            poseStack.popPose();
        }
    }

    private static boolean firstPerson(Minecraft client, int entityId) {
        return client.player != null && client.player.getId() == entityId && client.options.getCameraType().isFirstPerson();
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || CASTS.isEmpty() && BURSTS.isEmpty()) {
            return;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = context.poseStack();
        Vec3 camera = context.levelState().cameraRenderState.pos;
        SubmitNodeCollector out = context.submitNodeCollector();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        CASTS.forEach((id, cast) -> {
            float time = cast.age + partialTick;
            if (cast.phase == Phase.GRIND) {
                // Mas maliit sa sariling mata para kita pa ang dinidikdik.
                float size = Mth.lerp(JutsuShapes.ease(time / Jutsu.RASENGAN_GRIND), 0.4F, 1.0F) * (firstPerson(client, id) ? 0.5F : 1);
                out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                        JutsuShapes.rasengan(pose, buffer, cast.pos, size, time * 1.5F, 1));
            }
            if (cast.trail.size() > 1 && cast.phase != Phase.BLAST) {
                List<Vec3> trail = List.copyOf(cast.trail);
                float fade = cast.phase == Phase.RUSH ? 1 : Mth.clamp(1 - time / 8, 0, 1);
                int end = trail.size() - (firstPerson(client, id) ? 2 : 1); // sa sariling mata, huwag dumaan sa camera
                out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                    RandomSource random = RandomSource.create(cast.age * 131L);
                    for (int i = 0; i < end; i++) {
                        JutsuShapes.trail(pose, buffer, cast.jutsu, trail.get(i), trail.get(i + 1), fade * (i + 1) / trail.size(), random);
                    }
                });
            }
        });
        for (Burst burst : BURSTS) {
            float time = burst.age + partialTick;
            // Kumukupas kapag nasa mismong mata, para hindi matakpan ang buong screen.
            float clear = Mth.clamp((float) (camera.distanceTo(burst.pos) - 1) / 2.5F, 0, 1);
            poseStack.pushPose();
            poseStack.translate(burst.pos.x, burst.pos.y, burst.pos.z);
            poseStack.rotate(Axis.YP.rotationDegrees(-burst.yaw));
            poseStack.rotate(Axis.XP.rotationDegrees(burst.pitch));
            out.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                if (burst.jutsu == Jutsu.CHIDORI) {
                    JutsuShapes.lightningBurst(pose, buffer, time, clear, burst.seed);
                } else {
                    JutsuShapes.rasenganBlast(pose, buffer, time, clear);
                }
            });
            poseStack.popPose();
        }
        poseStack.popPose();
    }
}
