package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.SpiritBombEntity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * "Spirit Bomb" (konsepto: Genkidama) — may casting time (5 segundo, vanilla
 * charge-up item mechanic: getUseDuration + onUseTick + finishUsingItem/releaseUsing,
 * parehong ginagamit ng bow). Habang nagcha-charge: lumalaking berdeng particle orb sa
 * ulo ng caster, at dumidilim ang paligid (client/SpiritBombDarkness — itsura lang,
 * hindi ginagalaw ang totoong panahon ng mundo).
 *
 * Pagkatapos ng buong charge, HINDI na sumasabog agad sa kinatatayuan ng caster —
 * inihahagis muna ito bilang SpiritBombEntity papunta sa tinitingnan niya, at DOON pa
 * lang sa entity nangyayari ang buong "100x TNT" na detonation.
 */
public class SpiritBombItem extends Item {
    private static final DustParticleOptions SPIRIT_GREEN = new DustParticleOptions(0x7CFC00, 3.0F);

    private static final int CHARGE_TICKS = 100; // 5 segundong casting time
    private static final int COOLDOWN_TICKS = 1200; // 60 segundo — pinakamatagal na cooldown

    public SpiritBombItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }

        // Ito ang talagang nagsisimula ng "charging" state (parehong ginagawa ng
        // vanilla bow) — bawat tick pagkatapos nito, tatawagin ang onUseTick, hanggang
        // sa matapos (finishUsingItem) o mapigil (releaseUsing).
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return CHARGE_TICKS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseTicks) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        int elapsed = CHARGE_TICKS - remainingUseTicks;

        spawnChargeParticles(serverLevel, livingEntity, elapsed);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel && livingEntity instanceof Player player) {
            throwSpiritBomb(serverLevel, player, stack);
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        }
        return stack;
    }

    /** Inihahagis ang SpiritBombEntity papunta sa tinitingnan ng player — mabagal at malaki. */
    private void throwSpiritBomb(ServerLevel serverLevel, Player player, ItemStack stack) {
        SpiritBombEntity bomb = new SpiritBombEntity(serverLevel, player, stack.copy());
        bomb.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.1F, 0.0F);
        serverLevel.addFreshEntity(bomb);
    }

    /** Lumalaking berdeng particle orb sa ulo ng caster habang tumatagal ang charge. */
    private void spawnChargeParticles(ServerLevel serverLevel, LivingEntity caster, int elapsed) {
        double progress = elapsed / (double) CHARGE_TICKS;
        double radius = 0.3 + progress * 1.8;
        double orbY = caster.getY() + caster.getBbHeight() + 0.8;

        int points = 10 + (int) (progress * 20);
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2 / points) * i + elapsed * 0.3;
            double px = caster.getX() + Math.cos(angle) * radius;
            double pz = caster.getZ() + Math.sin(angle) * radius;
            serverLevel.sendParticles(SPIRIT_GREEN, px, orbY, pz, 1, 0, 0, 0, 0.0);
        }
        serverLevel.sendParticles(ParticleTypes.END_ROD, caster.getX(), orbY, caster.getZ(), 1, 0.05, 0.05, 0.05, 0.0);
    }
}
