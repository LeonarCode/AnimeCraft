package com.leonard.animecraft.client.guild;

import com.leonard.animecraft.client.sword.SwordPose;
import com.leonard.animecraft.entity.GuildMageEntity;
import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.MagicSpellEntity;
import com.leonard.animecraft.item.AmuletItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Magic circle at pose ng player na gumagamit ng amulet. */
public final class MagicVfx {
    private static final Map<Integer, Cast> CASTS = new HashMap<>();

    private static final class Cast {
        private MagicElement element = MagicElement.FIRE;
        private boolean rightArm = true;
        private float amount;
        private float oldAmount;
        private float great; // 0 hanggang 1: paglaki tungo sa dakilang salamangka
        private float oldGreat;
    }

    private MagicVfx() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(MagicVfx::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(MagicVfx::render);
    }

    private static void tick(Minecraft client) {
        if (client.level == null) {
            CASTS.clear();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        for (Player player : client.level.players()) {
            Cast cast = CASTS.get(player.getId());
            if (cast != null) {
                cast.oldAmount = cast.amount;
                cast.oldGreat = cast.great;
            }
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof AmuletItem amulet) {
                cast = begin(player, amulet.element, player.getUsedItemHand());
                cast.great = Mth.clamp((player.getTicksUsingItem() - 5F) / (AmuletItem.GREAT_TICKS - 5), 0, 1);
                gather(client, player, cast);
            } else if (cast != null) {
                cast.amount = Math.max(0, cast.amount - 0.16F);
            }
        }
        for (Entity entity : client.level.entitiesForRendering()) { // mabilis na pindot: ang bira mismo ang magpapakita ng circle
            if (entity instanceof MagicSpellEntity spell && spell.tickCount <= 1 && spell.caster() instanceof Player player
                    && !player.isUsingItem()) {
                Cast cast = CASTS.get(player.getId());
                begin(player, spell.element(), cast == null ? hand(player) : null);
            }
        }
        CASTS.entrySet().removeIf(entry -> entry.getValue().amount <= 0 && entry.getValue().oldAmount <= 0
                || client.level.getEntity(entry.getKey()) == null);
    }

    private static InteractionHand hand(Player player) {
        return player.getMainHandItem().getItem() instanceof AmuletItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    private static Cast begin(Player player, MagicElement element, InteractionHand hand) {
        Cast cast = CASTS.computeIfAbsent(player.getId(), id -> new Cast());
        cast.element = element;
        cast.amount = Math.min(1, Math.max(0.7F, cast.amount + 0.15F));
        if (hand != null) {
            cast.rightArm = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        }
        return cast;
    }

    /** Hinihigop ng circle ang elemento habang nag-iipon. */
    private static void gather(Minecraft client, Player player, Cast cast) {
        if (cast.great <= 0) {
            return;
        }
        RandomSource random = client.level.getRandom();
        Vec3 center = GuildMageEntity.circle(player.getEyePosition(), player.getLookAngle().scale(1.3));
        for (int i = 0; i < 2; i++) {
            Vec3 from = center.add(new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(1.1));
            Vec3 pull = center.subtract(from).scale(0.09);
            client.level.addParticle(cast.element.particle(), from.x, from.y, from.z, pull.x, pull.y, pull.z);
        }
    }

    /** Nakaunat ang kamay na may amulet; nakaalalay ang kabila kapag dakila ang binubuo. */
    public static SwordPose pose(Player player, float partialTick) {
        Cast cast = CASTS.get(player.getId());
        if (cast == null) {
            return SwordPose.NONE;
        }
        float amount = Mth.lerp(partialTick, cast.oldAmount, cast.amount);
        float great = Mth.lerp(partialTick, cast.oldGreat, cast.great);
        float pitch = player.getViewXRot(partialTick) * Mth.DEG_TO_RAD;
        float palm = pitch - 1.55F + Mth.sin((player.tickCount + partialTick) * 1.3F) * 0.03F * great;
        float other = Mth.lerp(great, -0.35F, pitch - 1.45F);
        return cast.rightArm ? new SwordPose(amount, palm, 0.1F, other, 0.1F + 0.25F * great, 0, 0)
                : new SwordPose(amount, other, -0.1F - 0.25F * great, palm, -0.1F, 0, 0);
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || CASTS.isEmpty()) {
            return;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.levelState().cameraRenderState.pos;
        PoseStack poseStack = context.poseStack();
        CASTS.forEach((id, cast) -> {
            float amount = Mth.lerp(partialTick, cast.oldAmount, cast.amount);
            if (amount < 0.03F || !(client.level.getEntity(id) instanceof AbstractClientPlayer player) || player.isInvisible()) {
                return;
            }
            float great = Mth.lerp(partialTick, cast.oldGreat, cast.great);
            float time = (player.tickCount + partialTick) * (2 + great * 2);
            Vec3 eye = player.getEyePosition(partialTick);
            Vec3 look = player.getViewVector(partialTick);
            boolean firstPerson = player == client.getCameraEntity() && client.options.getCameraType().isFirstPerson();
            Vec3 center;
            float radius;
            if (firstPerson) { // maliit at nasa gilid, para kita pa rin ang tinatamaan
                Vec3 right = Vec3.directionFromRotation(0, player.getViewYRot(partialTick) + 90);
                Vec3 up = right.cross(look);
                center = eye.add(look.scale(1.5)).add(right.scale((cast.rightArm ? 0.62 : -0.62) * (1 + great * 0.1))).add(up.scale(-0.34 - great * 0.08));
                radius = 0.36F + 0.16F * great;
            } else {
                center = GuildMageEntity.circle(eye, look.scale(1 + great * 0.3));
                radius = 0.8F + 0.7F * great;
            }
            Vec3 at = center.subtract(camera);
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                MagicShapes.circle(pose, buffer, Vec3.ZERO, look, radius * amount, time, amount, cast.element.color);
                if (great > 0.05F) { // ikalawa at ikatlong bilog sa unahan
                    MagicShapes.circle(pose, buffer, look.scale(0.35 * great), look, radius * 0.62F * great * amount, -time, amount * great, cast.element.color);
                    if (great >= 1) {
                        MagicShapes.circle(pose, buffer, look.scale(0.65), look, radius * 0.34F * amount, time, amount, cast.element.color);
                    }
                }
            });
            poseStack.popPose();
        });
    }
}
