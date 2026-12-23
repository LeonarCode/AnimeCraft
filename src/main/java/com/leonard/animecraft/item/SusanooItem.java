package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.SusanooEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 3 behaviors ng isang right-click, depende sa kasalukuyang estado:
 * 1) Walang aktibong guardian         -> mag-summon.
 * 2) May aktibo, naka-SNEAK            -> i-dismiss (pareho ng G, tingnan ang GearInput).
 * 3) May aktibo, hindi naka-sneak      -> hihilahin ang bow, saka lilipad ang palaso.
 *
 * Ang hiwa (left-click) ay nasa SusanooEffects.java, kahit anong hawak mong item.
 */
public final class SusanooItem extends Item {
    private static final int SUMMON_COOLDOWN_TICKS = 20; // 1 segundo, pang-iwas sa di-sinasadyang double click

    public SusanooItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            // Ang Susanoo ang gagalaw sa pana, hindi ang kamay ng player.
            return SusanooEntity.of(player) != null && !player.isShiftKeyDown()
                    ? InteractionResult.CONSUME : InteractionResult.SUCCESS;
        }

        if (!(serverPlayer.level() instanceof ServerLevel serverLevel)) {
            return InteractionResult.FAIL;
        }

        SusanooEntity guardian = SusanooEntity.of(serverPlayer);

        if (guardian == null) {
            if (player.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.FAIL;
            }
            summon(serverPlayer, serverLevel);
            serverPlayer.getCooldowns().addCooldown(stack, SUMMON_COOLDOWN_TICKS);
            return InteractionResult.SUCCESS;
        }

        if (serverPlayer.isShiftKeyDown()) {
            SusanooEffects.dismiss(serverPlayer);
            return InteractionResult.SUCCESS;
        }

        return guardian.startBow() ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    private void summon(ServerPlayer player, ServerLevel level) {
        SusanooEntity guardian = new SusanooEntity(ModEntityTypes.SUSANOO, level);
        guardian.setPos(player.getX(), player.getY(), player.getZ());
        guardian.setOwner(player);
        level.addFreshEntity(guardian);

        level.sendParticles(ParticleTypes.PORTAL,
                player.getX(), player.getY() + 1.0, player.getZ(), 60, 0.5, 1.5, 0.5, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.7F);
    }
}
