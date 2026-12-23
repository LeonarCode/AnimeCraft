package com.leonard.animecraft.sword;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Right-click: signature move. Ang left-click na hiwa ay nasa SwordAttackMixin papuntang SwordServer. */
public class AnimeSwordItem extends Item {
    private final SwordStyle style;

    public AnimeSwordItem(SwordStyle style, Properties properties) {
        super(properties);
        this.style = style;
    }

    public SwordStyle style() {
        return style;
    }

    /** CONSUME: ang pose ng move ang galaw ng kamay, hindi ang karaniwang swing. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SwordServer.cast(serverPlayer, stack, style)) {
                return InteractionResult.FAIL;
            }
            player.getCooldowns().addCooldown(stack, style.cooldown);
        }
        return InteractionResult.CONSUME;
    }
}
