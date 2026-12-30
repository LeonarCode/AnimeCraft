package com.leonard.animecraft.client.eye;

import com.leonard.animecraft.entity.GravityTombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Iginuhit na buwan mula sa balat ng nahukay na mga block: hindi nakakalipad ang totoong block. */
final class TombMoon {
    private static final Direction[] SIDES = Direction.values();
    /** Mga nakalabas na mukha bawat laki: x, y, z, gilid, at random na pampili ng block. */
    private static final Map<Integer, int[]> SHELLS = new HashMap<>();

    private TombMoon() {
    }

    static List<TextureAtlasSprite> sprites(GravityTombEntity tomb) {
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        List<TextureAtlasSprite> sprites = new ArrayList<>();
        for (GravityTombEntity.Chunk chunk : tomb.chunks()) {
            sprites.add(models.getParticleMaterial(chunk.state()).sprite());
        }
        if (sprites.isEmpty()) {
            BlockState stone = Blocks.STONE.defaultBlockState();
            sprites.add(models.getParticleMaterial(stone).sprite());
        }
        return sprites;
    }

    private static int[] shell(int radius) {
        return SHELLS.computeIfAbsent(radius, size -> {
            List<Integer> faces = new ArrayList<>();
            for (int x = -size; x <= size; x++) {
                for (int y = -size; y <= size; y++) {
                    for (int z = -size; z <= size; z++) {
                        if (!inside(x, y, z, size)) {
                            continue;
                        }
                        for (Direction side : SIDES) {
                            if (!inside(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ(), size)) {
                                int hash = x * 73856093 ^ y * 19349663 ^ z * 83492791;
                                faces.addAll(List.of(x, y, z, side.ordinal(), (hash ^ hash >>> 15) & 0xFFFF));
                            }
                        }
                    }
                }
            }
            return faces.stream().mapToInt(Integer::intValue).toArray();
        });
    }

    private static boolean inside(int x, int y, int z, int radius) {
        return x * x + y * y + z * z <= radius * radius;
    }

    /** @param camera puwesto ng camera sa sariling espasyo ng buwan */
    static void draw(PoseStack.Pose pose, VertexConsumer buffer, int radius, Vec3 camera, List<TextureAtlasSprite> sprites, int color, int light) {
        int[] faces = shell(radius);
        for (int i = 0; i < faces.length; i += 5) {
            Direction side = SIDES[faces[i + 3]];
            float nx = side.getStepX();
            float ny = side.getStepY();
            float nz = side.getStepZ();
            float x = faces[i] + nx * 0.5F;
            float y = faces[i + 1] + ny * 0.5F;
            float z = faces[i + 2] + nz * 0.5F;
            if ((camera.x - x) * nx + (camera.y - y) * ny + (camera.z - z) * nz <= 0) {
                continue; // nakatalikod sa tumitingin
            }
            TextureAtlasSprite sprite = sprites.get(faces[i + 4] % sprites.size());
            boolean flat = ny != 0;
            float ux = flat || nz != 0 ? 0.5F : 0;
            float uz = nx != 0 ? 0.5F : 0;
            float vy = flat ? 0 : -0.5F;
            float vz = flat ? 0.5F : 0;
            for (int corner = 0; corner < 4; corner++) {
                int u = corner == 1 || corner == 2 ? 1 : -1;
                int v = corner >= 2 ? 1 : -1;
                buffer.addVertex(pose, x + ux * u, y + vy * v, z + uz * u + vz * v).setColor(color)
                        .setUv(u > 0 ? sprite.getU1() : sprite.getU0(), v > 0 ? sprite.getV1() : sprite.getV0())
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
            }
        }
    }
}
