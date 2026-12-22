package com.leonard.animecraft.client.gear;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.gear.Cable;
import com.leonard.animecraft.gear.GearServer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Bakal na cable mula sa balakang: lumilipad palabas nang may alon, humihigpit, at binabawi pagbitaw. */
public final class CableRenderer {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/gear_cable.png");
    private static final double SHOOT_SPEED = 11.0; // blocks bawat tick; itsura lang, agad ang kabit sa server
    private static final double RETRACT_TICKS = 4.0;
    private static final float THICKNESS = 0.022F;
    private static final float HOOK_THICKNESS = 0.085F;

    private static final Map<Key, Shot> SHOTS = new HashMap<>();

    private CableRenderer() {
    }

    public static void initialize() {
        LevelRenderEvents.COLLECT_SUBMITS.register(CableRenderer::render);
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            SHOTS.clear();
            return;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = client.level.getGameTime() + partialTick;

        Set<Key> attached = new HashSet<>();
        for (AbstractClientPlayer player : client.level.players()) {
            for (Cable cable : GearServer.state(player).cables()) {
                Key key = new Key(player.getId(), cable);
                attached.add(key);
                SHOTS.computeIfAbsent(key, k -> new Shot(now));
            }
        }

        Vec3 camera = context.levelState().cameraRenderState.pos;
        PoseStack poseStack = context.poseStack();
        Iterator<Map.Entry<Key, Shot>> shots = SHOTS.entrySet().iterator();
        while (shots.hasNext()) {
            Map.Entry<Key, Shot> entry = shots.next();
            Shot shot = entry.getValue();
            if (!attached.contains(entry.getKey()) && shot.releasedAt < 0) {
                shot.releasedAt = now;
            }
            double retract = shot.releasedAt < 0 ? 0.0 : (now - shot.releasedAt) / RETRACT_TICKS;
            if (retract >= 1.0 || now < shot.firedAt
                    || !(client.level.getEntity(entry.getKey().playerId) instanceof AbstractClientPlayer player)) {
                shots.remove();
                continue;
            }
            Cable cable = entry.getKey().cable;
            Vec3 hip = hip(player, cable.left(), partialTick);
            Vec3 rope = cable.anchor().subtract(hip);
            double shootOut = Math.min(1.0, (now - shot.firedAt + 0.4) * SHOOT_SPEED / Math.max(1.0, rope.length()));
            Vec3 end = hip.add(rope.scale(shootOut * (1.0 - retract)));
            double slack = Math.max(1.0 - shootOut, retract) * 0.45
                    + 0.05 * Math.exp(-(now - shot.firedAt) * 0.35); // panginginig pagkakabit
            submit(context, poseStack, hip.subtract(camera), end.subtract(camera), slack, now);
        }
    }

    private static Vec3 hip(AbstractClientPlayer player, boolean left, float partialTick) {
        float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        Vec3 side = Vec3.directionFromRotation(0, yaw + (left ? -90 : 90)).scale(0.34);
        Vec3 front = Vec3.directionFromRotation(0, yaw).scale(0.12);
        return player.getPosition(partialTick).add(side).add(front).add(0, player.getBbHeight() * 0.46, 0);
    }

    private static void submit(LevelRenderContext context, PoseStack poseStack, Vec3 from, Vec3 to,
                               double slack, double time) {
        Vec3 rope = to.subtract(from);
        if (rope.lengthSqr() < 0.01) {
            return;
        }
        Vec3 direction = rope.normalize();
        Vec3 side = direction.cross(Math.abs(direction.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(direction);
        int segments = Mth.clamp((int) (rope.length() * 1.5), 4, 60);
        context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, buffer) -> {
            Vec3 previous = from;
            for (int i = 1; i <= segments; i++) {
                double t = (double) i / segments;
                double wave = Math.sin(t * Math.PI * 5 - time * 1.8) * Math.sin(t * Math.PI) * slack;
                double coil = Math.cos(t * Math.PI * 5 - time * 1.8) * Math.sin(t * Math.PI) * slack;
                Vec3 next = from.add(rope.scale(t)).add(side.scale(wave)).add(up.scale(coil));
                tube(pose, buffer, previous, next, side, up, THICKNESS);
                previous = next;
            }
            tube(pose, buffer, to.subtract(direction.scale(0.35)), to.add(direction.scale(0.05)), side, up, HOOK_THICKNESS);
        });
    }

    /** Parihabang tubo na may apat na gilid sa pagitan ng dalawang punto. */
    private static void tube(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, Vec3 side, Vec3 up, float r) {
        Vec3[] corners = {side.scale(r).add(up.scale(r)), side.scale(-r).add(up.scale(r)),
                side.scale(-r).add(up.scale(-r)), side.scale(r).add(up.scale(-r))};
        Vec3[] normals = {up, side.scale(-1), up.scale(-1), side};
        for (int i = 0; i < 4; i++) {
            Vec3 c = corners[i];
            Vec3 d = corners[(i + 1) % 4];
            vertex(pose, buffer, a.add(c), 0, 0, normals[i]);
            vertex(pose, buffer, a.add(d), 1, 0, normals[i]);
            vertex(pose, buffer, b.add(d), 1, 1, normals[i]);
            vertex(pose, buffer, b.add(c), 0, 1, normals[i]);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 pos, float u, float v, Vec3 normal) {
        buffer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.pack(6, 15))
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    private record Key(int playerId, Cable cable) {
    }

    private static final class Shot {
        private final double firedAt;
        private double releasedAt = -1;

        private Shot(double firedAt) {
            this.firedAt = firedAt;
        }
    }
}
