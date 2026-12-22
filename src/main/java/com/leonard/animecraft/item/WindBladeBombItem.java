package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.WindBladeBombEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Item na hawak ng player — kapag ginamit, naghahagis ng WindBladeBombEntity papunta
 * sa tinitingnan niyang direksyon (parehong "throwable" na pattern gamit sa snowball/
 * ender pearl ng vanilla, Projectile#shootFromRotation).
 */
public class WindBladeBombItem extends Item {
    private static final int COOLDOWN_TICKS = 100; // 5 segundo

    public WindBladeBombItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            WindBladeBombEntity bomb = new WindBladeBombEntity(level, player, stack.copy());
            bomb.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
            bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.4F, 1.0F);
            level.addFreshEntity(bomb);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.PLAYERS, 1.0F, 1.3F);
        }

        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        return InteractionResult.SUCCESS;
    }
}
