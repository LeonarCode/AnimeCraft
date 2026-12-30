package com.leonard.animecraft.client.eye;

import com.leonard.animecraft.client.SecondMoonSky;
import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.client.ki.RepulsionShapes;
import com.leonard.animecraft.entity.GravityTombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.leonard.animecraft.client.Quads.argb;

/** Itim na bola, mga tipak ng lupa na umiikot paakyat, at ang pagsara ng buwan. Totoong blocks ang buwan mismo. */
public class GravityTombRenderer extends EntityRenderer<GravityTombEntity, GravityTombRenderer.State> {
    private static final int HOLD_TICKS = 8; // nasa pagitan pa ng mga palad ang bola

    private record Rock(Vec3 at, float turn, float size, MovingBlockRenderState block) {
    }

    public GravityTombRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GravityTombEntity tomb, State state, float partialTick) {
        super.extractRenderState(tomb, state, partialTick);
        state.time = tomb.time(partialTick);
        Vec3 core = tomb.position();
        state.ground = tomb.groundCenter().subtract(core);
        state.hand = Vec3.ZERO;
        Entity caster = tomb.caster();
        if (caster != null) {
            state.hand = caster.getEyePosition(partialTick).add(caster.getViewVector(partialTick).scale(0.9)).subtract(0, 0.35, 0).subtract(core);
        }
        state.radius = tomb.radius();
        state.moon = tomb.moonRadius(state.time);
        state.grand = tomb.isGrand();
        state.sprites = state.grand && state.moon >= 1 ? TombMoon.sprites(tomb) : List.of();
        state.rocks.clear();
        if (!(tomb.level() instanceof ClientLevel level)) {
            return;
        }
        float moon = tomb.moonRadius(state.time);
        for (GravityTombEntity.Chunk chunk : tomb.chunks()) {
            float t = chunk.progress(state.time);
            if (t <= 0 || t >= 1) {
                continue;
            }
            Vec3 start = chunk.start().subtract(core);
            double height = Mth.lerp(t * t, start.y, start.y / start.length() * moon);
            double flat = Mth.lerp(t, start.horizontalDistance(), start.horizontalDistance() / start.length() * moon) * (1 + 0.35 * Math.sin(t * Math.PI));
            double angle = Math.atan2(start.z, start.x) + t * t * 3;
            Vec3 at = new Vec3(Math.cos(angle) * flat, height, Math.sin(angle) * flat);
            MovingBlockRenderState block = new MovingBlockRenderState();
            BlockPos origin = BlockPos.containing(chunk.start());
            block.randomSeedPos = origin;
            block.blockPos = BlockPos.containing(core.add(at));
            block.blockState = chunk.state();
            block.biome = level.getBiome(origin);
            block.cardinalLighting = level.cardinalLighting();
            block.lightEngine = level.getLightEngine();
            state.rocks.add(new Rock(at, chunk.turn() + state.time * 0.12F * chunk.size(), chunk.size(), block));
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        Vec3 camera = cameraState.pos.subtract(state.x, state.y, state.z);
        for (Rock rock : state.rocks) {
            poseStack.pushPose();
            poseStack.translate(rock.at.x, rock.at.y, rock.at.z);
            poseStack.rotate(Axis.YP.rotation(rock.turn));
            poseStack.rotate(Axis.XP.rotation(rock.turn * 0.7F));
            poseStack.scale(rock.size, rock.size, rock.size);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            collector.submitMovingBlock(poseStack, rock.block, state.outlineColor);
            poseStack.popPose();
        }
        float time = state.time;
        float moon = state.moon;
        if (state.grand && moon >= 1) {
            submitMoon(state, poseStack, collector, camera);
        }
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            if (time < GravityTombEntity.SEAL_TICKS) {
                float fly = JutsuShapes.ease((time - HOLD_TICKS) / (GravityTombEntity.ORB_TICKS - HOLD_TICKS));
                Vec3 at = state.hand.lerp(Vec3.ZERO, fly);
                float radius = Mth.lerp(fly, 0.13F * JutsuShapes.ease(time / 5), 1.5F) * (1 + 0.05F * Mth.sin(time * 1.1F));
                if (moon < radius) { // natakpan na ng lupa pagkatapos
                    EyeShapes.orb(pose, buffer, at, camera, radius, time);
                }
                float pulling = Mth.clamp((time - GravityTombEntity.ORB_TICKS) / 10, 0, 1);
                if (pulling > 0) {
                    EyeShapes.pull(pose, buffer, state.ground, state.radius, Math.max(1.5F, moon), time, pulling);
                }
            } else {
                float t = (time - GravityTombEntity.SEAL_TICKS) / (GravityTombEntity.END_TICKS - GravityTombEntity.SEAL_TICKS);
                if (t < 1) {
                    EyeShapes.seal(pose, buffer, camera, state.radius, t);
                }
            }
        });
        super.submit(state, poseStack, collector, cameraState);
    }

    /** Paakyat, umiikot, lumiliit at nagliliwanag hanggang maging buwan. */
    private static void submitMoon(State state, PoseStack poseStack, SubmitNodeCollector collector, Vec3 camera) {
        float rise = GravityTombEntity.rise(state.time);
        Vec3 at = new Vec3(0, GravityTombEntity.lift(state.time), 0);
        Vec3 sky = SecondMoonSky.direction();
        if (sky.y > 0.1) { // gabi: papunta sa mismong puwesto ng pangalawang buwan
            Vec3 seen = at.subtract(camera);
            float steer = JutsuShapes.ease((rise - 0.3F) / 0.65F);
            at = camera.add(seen.normalize().lerp(sky, steer).normalize().scale(seen.length()));
        }
        Vec3 place = at;
        float turn = rise * rise * 2.5F;
        float scale = 1 - 0.55F * rise;
        Vec3 local = camera.subtract(place).yRot(-turn).scale(1 / scale);
        int green = (int) Mth.lerp(rise, 255, 200);
        int blue = (int) Mth.lerp(rise, 255, 190);
        int light = LightCoordsUtil.pack(6 + (int) (9 * rise), 15);
        List<TextureAtlasSprite> sprites = state.sprites;
        poseStack.pushPose();
        poseStack.translate(place.x, place.y, place.z);
        poseStack.rotate(Axis.YP.rotation(turn));
        poseStack.scale(scale, scale, scale);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(sprites.getFirst().atlasLocation()), (pose, buffer) ->
                TombMoon.draw(pose, buffer, (int) state.moon, local, sprites, 0xFFFF0000 | green << 8 | blue, light));
        poseStack.popPose();
        // Nilalamon ng hamog ang mga block sa malayo; ang liwanag na ito ang maiiwan at magiging buwan.
        float glow = JutsuShapes.ease((rise - 0.25F) / 0.5F);
        if (glow > 0) {
            float radius = state.radius * scale;
            float alpha = 1 - JutsuShapes.ease((rise - 0.92F) / 0.08F);
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                JutsuShapes.sphere(pose, buffer, place, radius * 1.04F, argb(0xE8A89C, glow * alpha * 0.75F));
                RepulsionShapes.shell(pose, buffer, place, camera, radius * 1.5F, glow * alpha * 0.6F, 0xE88C80);
            });
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(GravityTombEntity tomb, float partialTick) {
        return super.getBoundingBoxForCulling(tomb, partialTick).inflate(tomb.isGrand() ? 420 : 40); // kasama ang kamay ng caster
    }

    public static class State extends EntityRenderState {
        private final List<Rock> rocks = new ArrayList<>();
        private List<TextureAtlasSprite> sprites = List.of();
        private boolean grand;
        private int radius;
        private float moon;
        private float time;
        private Vec3 ground = Vec3.ZERO;
        private Vec3 hand = Vec3.ZERO;
    }
}
