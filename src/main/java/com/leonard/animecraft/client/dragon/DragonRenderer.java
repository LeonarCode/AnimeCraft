package com.leonard.animecraft.client.dragon;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.Quads;
import com.leonard.animecraft.client.monster.GlowLayer;
import com.leonard.animecraft.entity.dragon.DragonElement;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Function;

import com.leonard.animecraft.entity.ModEntityTypes;

/** Iisang renderer para sa anim: modelo at texture ayon sa elemento, saka ang buga at kidlat sa ibabaw. */
public class DragonRenderer<T extends ElementalDragonEntity> extends MobRenderer<T, DragonRenderState, DragonModel> {
    private static final int WINDUP = ElementalDragonEntity.WINDUP;
    /** Ilang tick ang pagitan ng magkasunod na bahagi ng mahabang katawan. */
    private static final float SEGMENT_LAG = 2;

    private final DragonElement element;
    private final Identifier texture;
    private final float scale;

    private DragonRenderer(EntityRendererProvider.Context context, DragonElement element, DragonModel model, float scale) {
        super(context, model, 1.8F);
        this.element = element;
        this.scale = scale;
        texture = Animecraft.id("textures/entity/" + element.id() + ".png");
        addLayer(new GlowLayer<>(this, Animecraft.id("textures/entity/" + element.id() + "_glow.png")));
    }

    public static void initialize() {
        register(ModEntityTypes.FIRE_DRAGON, DragonElement.FIRE, 2, LeggedDragonModel::createFire, root -> new LeggedDragonModel(root, 0.3F));
        register(ModEntityTypes.ICE_DRAGON, DragonElement.ICE, 2, LeggedDragonModel::createIce, root -> new LeggedDragonModel(root, 0.26F));
        register(ModEntityTypes.LIGHTNING_DRAGON, DragonElement.LIGHTNING, 2, LeggedDragonModel::createLightning, root -> new LeggedDragonModel(root, 0.5F));
        register(ModEntityTypes.EARTH_DRAGON, DragonElement.EARTH, 2.2F, LeggedDragonModel::createEarth, root -> new LeggedDragonModel(root, 0));
        register(ModEntityTypes.WIND_DRAGON, DragonElement.WIND, 2, SerpentDragonModel::createWind, root -> new SerpentDragonModel(root, false));
        register(ModEntityTypes.WATER_DRAGON, DragonElement.WATER, 2.1F, SerpentDragonModel::createWater, root -> new SerpentDragonModel(root, true));
        EntityRenderers.register(ModEntityTypes.DRAGON_HAZARD, DragonHazardRenderer::new);
    }

    private static <T extends ElementalDragonEntity> void register(EntityType<T> type, DragonElement element, float scale,
                                                                   ModelLayerRegistry.TexturedLayerDefinitionProvider layer,
                                                                   Function<ModelPart, DragonModel> model) {
        ModelLayerLocation location = new ModelLayerLocation(Animecraft.id(element.id()), "main");
        ModelLayerRegistry.registerModelLayer(location, layer);
        EntityRenderers.register(type, context -> new DragonRenderer<>(context, element, model.apply(context.bakeLayer(location)), scale));
    }

    @Override
    public DragonRenderState createRenderState() {
        return new DragonRenderState();
    }

    @Override
    public void extractRenderState(T dragon, DragonRenderState state, float partialTick) {
        super.extractRenderState(dragon, state, partialTick);
        state.attack = dragon.attack();
        state.attackTime = dragon.attackTime(partialTick);
        state.pitch = dragon.pitch(partialTick);
        state.roll = dragon.roll(partialTick);
        state.rest = dragon.rest(partialTick);
        state.carry = dragon.carry(partialTick);
        state.sitting = dragon.isInSittingPose();
        float roar = state.attack == Attack.NONE ? 0 : Mth.sin(Mth.clamp(state.attackTime / WINDUP, 0, 1) * Mth.PI) * 0.6F;
        state.jaw = state.attack == Attack.BREATH && state.attackTime > WINDUP * 0.5F ? 0.75F : roar;
        for (int i = 0; i < DragonRenderState.SEGMENTS; i++) {
            float now = 1 - partialTick + i * SEGMENT_LAG;
            float before = Math.max(0, now - SEGMENT_LAG);
            state.bendYaw[i] = Mth.clamp(Mth.wrapDegrees(dragon.pastYaw(now) - dragon.pastYaw(before)), -35, 35) * Mth.DEG_TO_RAD;
            state.bendPitch[i] = Mth.clamp(dragon.pastPitch(now) - dragon.pastPitch(before), -30, 30) * Mth.DEG_TO_RAD;
        }
        Vec3 origin = new Vec3(state.x, state.y, state.z);
        Vec3 mouth = dragon.mouth(partialTick);
        state.mouth = mouth.subtract(origin);
        state.line = dragon.aim(partialTick).subtract(mouth).normalize();
        state.reach = element.breathRange;
        if (state.attack == Attack.BREATH && element == DragonElement.WATER) { // humihinto ang sinag sa tinamaang block
            Vec3 end = dragon.level().clip(new ClipContext(mouth, mouth.add(state.line.scale(element.breathRange)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon)).getLocation();
            state.reach = end.distanceTo(mouth);
        }
        state.trail = element == DragonElement.LIGHTNING && state.attack == Attack.RUSH
                ? dragon.trail().stream().map(point -> point.subtract(origin).add(0, 1.6, 0)).toList() : List.of();
    }

    @Override
    protected void scale(DragonRenderState state, PoseStack poseStack) {
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public void submit(DragonRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.attack != Attack.NONE || element == DragonElement.LIGHTNING) {
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> effects(pose, buffer, state));
        }
    }

    private void effects(PoseStack.Pose pose, VertexConsumer buffer, DragonRenderState state) {
        DragonVfx vfx = new DragonVfx(pose, buffer);
        float age = state.ageInTicks;
        if (element == DragonElement.LIGHTNING) {
            sparks(vfx, state);
        }
        if (state.attack != Attack.BREATH) {
            return;
        }
        if (state.attackTime < WINDUP) {
            int[] colors = switch (element) {
                case FIRE -> new int[]{0xFFF3B0, 0xFF7A1C};
                case WIND -> new int[]{0xFFFFFF, 0x8CF0C4};
                case WATER -> new int[]{0xF4FDFF, 0x3FA9FF};
                default -> new int[]{0xFFFFFF, 0x9FE4FF};
            };
            vfx.gather(state.mouth, state.attackTime / WINDUP, age, colors[0], colors[1]);
            return;
        }
        double front = (state.attackTime - WINDUP) * 1.6;
        switch (element) {
            case FIRE, ICE -> vfx.plume(state.mouth, state.line, state.reach, front, element.breathSpread, age, element == DragonElement.ICE);
            case WIND -> vfx.gale(state.mouth, state.line, state.reach, front, element.breathSpread, age);
            case WATER -> vfx.torrent(state.mouth, state.line, Math.min(front * 1.4, state.reach), age);
            default -> {
            }
        }
    }

    /** Kumikislap na kidlat sa katawan, at bakas ng kidlat sa bawat sugod. */
    private static void sparks(DragonVfx vfx, DragonRenderState state) {
        RandomSource random = RandomSource.create((long) (state.ageInTicks / 2) * 31);
        int count = state.attack == Attack.NONE ? random.nextInt(3) : 9;
        for (int i = 0; i < count; i++) {
            Vec3 from = new Vec3((random.nextDouble() - 0.5) * 3, 0.6 + random.nextDouble() * 2.2, (random.nextDouble() - 0.5) * 3);
            Vec3 to = from.add((random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5) * 2, (random.nextDouble() - 0.5) * 3);
            vfx.bolt(from, to, 0.6, 0.03F, random, 0xFFFFE8, 0xFFE14A);
        }
        for (int i = 1; i < state.trail.size(); i++) {
            Vec3 a = state.trail.get(i - 1);
            Vec3 b = state.trail.get(i);
            if (a.distanceTo(b) > 0.8) {
                float width = 0.16F * (1 - (float) i / state.trail.size());
                vfx.bolt(a, b, 0.7, width, random, 0xFFFFF0, 0xFFD92E);
                vfx.bolt(a.add(0, 0.7, 0), b.add(0, 0.5, 0), 1.6, width * 0.4F, random, 0xFFFFF0, 0x7FD4FF);
            }
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(T dragon, float partialTick) {
        return super.getBoundingBoxForCulling(dragon, partialTick).inflate(20); // mahaba ang katawan at buga
    }

    @Override
    public Identifier getTextureLocation(DragonRenderState state) {
        return texture;
    }
}
