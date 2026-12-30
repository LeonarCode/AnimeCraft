package com.leonard.animecraft.client.eye;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.gear.GearVisuals;
import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.client.sword.SwordPose;
import com.leonard.animecraft.entity.GravityTombEntity;
import com.leonard.animecraft.entity.KamuiEntity;
import com.leonard.animecraft.entity.ShadowflameBurstEntity;
import com.leonard.animecraft.entity.TechniqueEntity;
import com.leonard.animecraft.item.ShadowflameEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** Client na bahagi ng mga teknik ng mata: pose at kinang ng caster, screen, at itsura ng tinatamaan. */
public final class EyeVfx {
    /** Itsura ng tinatamaan: gaano na nahigop ng Kamui, at kung nababalot ng shadowflame. */
    public record Victim(float swallowed, float spin, boolean burning) {
        public static final RenderStateDataKey<Victim> KEY = RenderStateDataKey.create(() -> "animecraft eye victim");
    }

    private static final DustParticleOptions BLOOD = new DustParticleOptions(0x7A0010, 0.45F);
    private static final Identifier VIGNETTE = Animecraft.id("textures/gui/eye_vignette.png");
    private static final Identifier KAMUI_EYE = Animecraft.id("textures/gui/eye_kamui.png");
    private static final Identifier FLAME_EYE = Animecraft.id("textures/gui/eye_flame.png");
    private static final int EYE_TEXTURE = 64;
    private static final float FLASH_TICKS = 16;
    private static final float POSE_TICKS = 26;
    private static final Map<Integer, TechniqueEntity> CASTS = new HashMap<>();
    private static final Map<Integer, KamuiEntity> WARPS = new HashMap<>();

    private EyeVfx() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(EyeVfx::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(EyeVfx::render);
        HudElementRegistry.addFirst(Animecraft.id("eye_technique"), EyeVfx::hud);
    }

    private static void tick(Minecraft client) {
        if (client.level == null) {
            CASTS.clear();
            WARPS.clear();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        CASTS.clear();
        WARPS.clear();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof TechniqueEntity technique && technique.caster() instanceof Player caster) {
                CASTS.merge(caster.getId(), technique, (a, b) -> a.time(0) < b.time(0) ? a : b); // ang pinakabago ang pose
                if (technique instanceof ShadowflameBurstEntity && technique.time(0) < 20 && technique.time(0) % 3 < 1) {
                    bleed(client, caster);
                }
            }
            if (entity instanceof KamuiEntity kamui) {
                WARPS.put(kamui.targetId(), kamui);
            }
            if (entity instanceof LivingEntity living && ShadowflameEffects.isBurning(living)) {
                smoulder(client, living);
            }
        }
    }

    /** Luhang dugo sa matang gumamit ng itim na apoy. */
    private static void bleed(Minecraft client, Player caster) {
        if (caster == client.getCameraEntity() && client.options.getCameraType().isFirstPerson()) {
            return;
        }
        Vec3 eye = eye(caster, 1).subtract(0, 0.08, 0);
        client.level.addParticle(BLOOD, eye.x, eye.y, eye.z, 0, -0.05, 0);
    }

    private static void smoulder(Minecraft client, LivingEntity living) {
        RandomSource random = client.level.getRandom();
        double reach = living.getBbWidth() * 0.7;
        for (int i = 0; i < 2; i++) {
            client.level.addParticle(i == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
                    living.getX() + (random.nextDouble() - 0.5) * 2 * reach, living.getY(0.4 + random.nextDouble() * 0.8),
                    living.getZ() + (random.nextDouble() - 0.5) * 2 * reach, 0, 0.05 + random.nextDouble() * 0.05, 0);
        }
    }

    /** Lakas ng yanig sa puwesto ng player. */
    public static float shake(Entity entity) {
        float time = entity instanceof TechniqueEntity technique ? technique.time(0) : 0;
        return switch (entity) {
            case GravityTombEntity tomb when tomb.isGrand() && time >= GravityTombEntity.SEAL_TICKS ->
                    Math.max(1.8F * Mth.clamp(1 - (time - GravityTombEntity.SEAL_TICKS) / 24, 0, 1), 0.45F * (1 - GravityTombEntity.rise(time)));
            case GravityTombEntity ignored -> time < GravityTombEntity.ORB_TICKS ? 0
                    : time < GravityTombEntity.SEAL_TICKS ? 0.35F : 1.3F * Mth.clamp(1 - (time - GravityTombEntity.SEAL_TICKS) / 18, 0, 1);
            case KamuiEntity ignored -> time < KamuiEntity.GONE_TICKS ? 0.12F : 0.5F;
            case ShadowflameBurstEntity ignored -> 0.6F * Mth.clamp(1 - time / 10, 0, 1);
            default -> 0;
        };
    }

    /** Pagdilim ng paligid: 0 = wala. */
    public static float darkness(Entity entity) {
        return switch (entity) {
            case GravityTombEntity tomb -> tomb.time(0) < GravityTombEntity.SEAL_TICKS ? 0.72F : 0;
            case ShadowflameBurstEntity burst -> burst.time(0) < ShadowflameBurstEntity.LIFE_TICKS - 2 ? 0.7F : 0;
            default -> 0;
        };
    }

    // --- Caster ---

    private static TechniqueEntity cast(Player player, float partialTick) {
        TechniqueEntity cast = CASTS.get(player.getId());
        return cast == null || cast instanceof GravityTombEntity || cast.isRemoved() || cast.time(partialTick) >= poseTicks(cast) ? null : cast;
    }

    /** Nakaturo hanggang magsara ang Kamui. */
    private static float poseTicks(TechniqueEntity cast) {
        return cast instanceof KamuiEntity ? KamuiEntity.CLOSE_TICKS : POSE_TICKS;
    }

    /** Ticks mula nang simulan ang Gravity Tomb; -1 kapag wala. */
    public static float tombTime(Player player, float partialTick) {
        return CASTS.get(player.getId()) instanceof GravityTombEntity tomb && !tomb.isRemoved() ? tomb.time(partialTick) : -1;
    }

    /** Kamui: nakaturo ang kamay sa target. Shadowflame: napapahawak sa dumudugong mata pagkatapos ng titig. */
    public static SwordPose pose(Player player, float partialTick) {
        TechniqueEntity cast = cast(player, partialTick);
        if (cast == null) {
            return SwordPose.NONE;
        }
        float time = cast.time(partialTick);
        float fade = 1 - JutsuShapes.ease((time - poseTicks(cast) + 6) / 6);
        float in = JutsuShapes.ease(time / 4);
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        float pitch = player.getViewXRot(partialTick) * Mth.DEG_TO_RAD;
        if (cast instanceof KamuiEntity) {
            float point = pitch - 1.5F + Mth.sin(time * 1.8F) * 0.03F;
            return left ? new SwordPose(in * fade, -0.3F, 0.35F, point, 0, 0, 0) : new SwordPose(in * fade, point, 0, -0.3F, -0.35F, 0, 0);
        }
        float cover = JutsuShapes.ease((time - 7) / 4);
        float hand = Mth.lerp(cover, -0.2F, -2.3F);
        float turn = Mth.lerp(cover, 0.3F, 0.55F);
        return left ? new SwordPose(in * fade, hand, turn, 0.15F, -0.25F, 14 * cover * fade, 0)
                : new SwordPose(in * fade, 0.15F, 0.25F, hand, -turn, 14 * cover * fade, 0);
    }

    /** Matang tinatakpan ng malayang kamay. */
    private static Vec3 eye(Player player, float partialTick) {
        Vec3 right = Vec3.directionFromRotation(0, player.getViewYRot(partialTick) + 90);
        return player.getEyePosition(partialTick).add(player.getViewVector(partialTick).scale(0.3))
                .add(right.scale(player.getMainArm() == HumanoidArm.LEFT ? 0.12 : -0.12));
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || CASTS.isEmpty()) {
            return;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.levelState().cameraRenderState.pos;
        PoseStack poseStack = context.poseStack();
        for (Player player : client.level.players()) {
            TechniqueEntity cast = cast(player, partialTick);
            if (cast == null || player.isInvisible() || player == client.getCameraEntity() && client.options.getCameraType().isFirstPerson()) {
                continue;
            }
            float time = cast.time(partialTick);
            float alpha = JutsuShapes.ease(time / 2) * (1 - JutsuShapes.ease((time - poseTicks(cast) + 12) / 8));
            Vec3 at = eye(player, partialTick).subtract(camera);
            Vec3 right = Vec3.directionFromRotation(0, player.getViewYRot(partialTick) + 90);
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                    EyeShapes.glint(pose, buffer, Vec3.ZERO, right, 0xFF2020, alpha));
            poseStack.popPose();
        }
    }

    /** Sa mata mismo ng caster: pulang gilid ng screen at ang umiikot na disenyo ng mata. */
    private static void hud(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        TechniqueEntity cast = client.player == null || !client.options.getCameraType().isFirstPerson() ? null : cast(client.player, partialTick);
        float strength = cast == null ? 0 : (1 - JutsuShapes.ease(cast.time(partialTick) / FLASH_TICKS)) * GearVisuals.effectScale();
        if (strength <= 0.01F) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        graphics.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0, 0, width, height, width, height, (int) (strength * 235) << 24 | 0xFFFFFF);
        float time = cast.time(partialTick);
        float scale = height * (0.62F + 0.05F * time) / EYE_TEXTURE;
        graphics.pose().pushMatrix();
        graphics.pose().translate(width / 2F, height / 2F);
        graphics.pose().rotate(time * 0.16F);
        graphics.pose().scale(scale, scale);
        graphics.blit(RenderPipelines.GUI_TEXTURED, cast instanceof KamuiEntity ? KAMUI_EYE : FLAME_EYE, -EYE_TEXTURE / 2, -EYE_TEXTURE / 2, 0, 0,
                EYE_TEXTURE, EYE_TEXTURE, EYE_TEXTURE, EYE_TEXTURE, (int) (strength * strength * 150) << 24 | 0xFFFFFF);
        graphics.pose().popMatrix();
    }

    // --- Tinatamaan ---

    public static Victim victim(LivingEntity entity, float partialTick) {
        KamuiEntity kamui = WARPS.get(entity.getId());
        boolean burning = ShadowflameEffects.isBurning(entity);
        if (kamui == null || kamui.isRemoved()) {
            return burning ? new Victim(0, 0, true) : null;
        }
        float swallowed = kamui.swallowed(partialTick);
        return new Victim(swallowed, swallowed * 9 + 0.05F * Mth.sin(kamui.time(partialTick) * 1.5F), burning);
    }

    /** Umiikot sa harap ng camera at lumiliit papunta sa gitna ng Kamui. */
    public static void twist(Victim victim, LivingEntityRenderState state, PoseStack poseStack, CameraRenderState camera) {
        Vec3 facing = camera.pos.subtract(state.x, state.y + state.boundingBoxHeight / 2, state.z).normalize();
        float size = Math.max(0.01F, 1 - victim.swallowed());
        poseStack.translate(0, state.boundingBoxHeight / 2, 0);
        poseStack.rotate(new Quaternionf().rotationAxis(victim.spin(), (float) facing.x, (float) facing.y, (float) facing.z));
        poseStack.scale(size, size, size);
        poseStack.translate(0, -state.boundingBoxHeight / 2, 0);
    }

    public static void burn(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float width = state.boundingBoxWidth;
        float height = state.boundingBoxHeight;
        float time = state.ageInTicks;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(EyeShapes.FLAME), (pose, buffer) ->
                EyeShapes.bodyFlames(pose, buffer, width, height, time));
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                EyeShapes.embers(pose, buffer, width, height + 1.4F, time, 0.9F, 18));
    }
}
