package com.leonard.animecraft.client.tenroot;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.client.monster.GlowLayer;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.TenrootEntity;
import com.leonard.animecraft.entity.TenrootEntity.Attack;
import com.leonard.animecraft.entity.TenrootEntity.Phase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dalawang modelo sa iisang entity: ang halimaw, at ang punong pinalit dito. */
public class TenrootRenderer extends MobRenderer<TenrootEntity, TenrootRenderState, EntityModel<TenrootRenderState>> {
    /** Ilang tick lumiliit ang halimaw bago lumabas ang puno. */
    static final float SHRINK = 22;
    private static final ModelLayerLocation BEAST = new ModelLayerLocation(Animecraft.id("tenroot"), "main");
    private static final ModelLayerLocation TREE = new ModelLayerLocation(Animecraft.id("tenroot"), "tree");
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/tenroot.png");
    private static final float BEAST_SCALE = 3;
    private static final float TREE_SCALE = 5;

    private final TenrootModel beast;
    private final RootTreeModel tree;

    private TenrootRenderer(EntityRendererProvider.Context context) {
        super(context, new TenrootModel(context.bakeLayer(BEAST)), 3);
        beast = (TenrootModel) model;
        tree = new RootTreeModel(context.bakeLayer(TREE));
        addLayer(new GlowLayer<>(this, Animecraft.id("textures/entity/tenroot_glow.png")));
    }

    public static void initialize() {
        ModelLayerRegistry.registerModelLayer(BEAST, TenrootModel::createLayer);
        ModelLayerRegistry.registerModelLayer(TREE, RootTreeModel::createLayer);
        EntityRenderers.register(ModEntityTypes.TENROOT, TenrootRenderer::new);
        EntityRenderers.register(ModEntityTypes.ROOT_BOMB, RootBombRenderer::new);
    }

    @Override
    public TenrootRenderState createRenderState() {
        return new TenrootRenderState();
    }

    @Override
    public void extractRenderState(TenrootEntity tenroot, TenrootRenderState state, float partialTick) {
        super.extractRenderState(tenroot, state, partialTick);
        state.phase = tenroot.phase();
        state.phaseTime = tenroot.phaseTime(partialTick);
        state.attack = tenroot.attack();
        state.attackTime = tenroot.attackTime(partialTick);
        Vec3 origin = new Vec3(state.x, state.y, state.z);
        state.mouth = tenroot.mouth(partialTick).subtract(origin);
        state.fruit = tenroot.fruit(partialTick).subtract(origin);
    }

    @Override
    protected void scale(TenrootRenderState state, PoseStack poseStack) {
        if (!state.tree()) {
            float shrink = state.phase == Phase.GROWING ? state.phaseTime / SHRINK : 0;
            float wide = BEAST_SCALE * (1 - shrink * 0.7F);
            poseStack.scale(wide, BEAST_SCALE * (1 + shrink * 0.35F), wide);
            return;
        }
        float grow = state.phase == Phase.GROWING
                ? JutsuShapes.ease(Mth.clamp((state.phaseTime - SHRINK) / (TenrootEntity.FRUIT_AT - SHRINK), 0, 1)) : 1;
        float wither = state.phase == Phase.EATEN ? Mth.clamp((state.phaseTime - Phase.EATEN.length + 60) / 60, 0, 1) : 0;
        float wide = TREE_SCALE * (0.22F + grow * 0.78F) * (1 - wither * 0.35F);
        poseStack.scale(wide, TREE_SCALE * (0.35F + grow * 0.65F) * (1 - wither * 0.25F), wide);
    }

    /** Nawawalan ng kulay ang puno matapos makuha ang bunga. */
    @Override
    protected int getModelTint(TenrootRenderState state) {
        if (state.phase != Phase.EATEN) {
            return super.getModelTint(state);
        }
        int light = (int) Mth.lerp(Mth.clamp(state.phaseTime / 80, 0, 1), 255, 120);
        return 0xFF000000 | light << 16 | light << 8 | light;
    }

    @Override
    public void submit(TenrootRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        model = state.tree() ? tree : beast;
        super.submit(state, poseStack, collector, camera);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> effects(pose, buffer, state));
    }

    private static void effects(PoseStack.Pose pose, VertexConsumer buffer, TenrootRenderState state) {
        float age = state.ageInTicks;
        if (state.attack == Attack.BOMB && state.attackTime < TenrootEntity.BOMB_WINDUP) {
            RootShapes.gather(pose, buffer, state.mouth, state.attackTime / TenrootEntity.BOMB_WINDUP, age);
        }
        if (state.phase == Phase.SEALED) {
            RootShapes.seal(pose, buffer, state.phaseTime / Phase.SEALED.length, age);
        } else if (state.phase == Phase.GROWING && state.phaseTime < SHRINK) {
            RootShapes.seal(pose, buffer, 1, age);
        }
        float fruit = switch (state.phase) {
            case GROWING -> Mth.clamp((state.phaseTime - TenrootEntity.FRUIT_AT) / (Phase.GROWING.length - TenrootEntity.FRUIT_AT), 0, 1);
            case RIPE -> 1 - state.phaseTime / Phase.RIPE.length * 0.8F;
            default -> 0;
        };
        if (fruit > 0.01F && state.deathTime <= 0) {
            RootShapes.fruit(pose, buffer, state.fruit, fruit, age);
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(TenrootEntity tenroot, float partialTick) {
        return super.getBoundingBoxForCulling(tenroot, partialTick).inflate(16, 10, 16);
    }

    @Override
    public Identifier getTextureLocation(TenrootRenderState state) {
        return TEXTURE;
    }
}
