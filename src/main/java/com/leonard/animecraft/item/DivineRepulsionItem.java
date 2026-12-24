package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.DivineRepulsionEntity;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** "Divine Repulsion" (konsepto: Almighty Push). Nasa DivineRepulsionEntity ang buong takbo. */
public class DivineRepulsionItem extends Item implements ArrivalCast {
    private static final int COOLDOWN_TICKS = 160;

    public DivineRepulsionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SwordServer.canAct(serverPlayer)) {
                return InteractionResult.FAIL;
            }
            cast(serverPlayer, hand, false);
        }
        return InteractionResult.CONSUME; // sariling pose ang gagalaw, hindi ang karaniwang swing
    }

    private static void cast(ServerPlayer player, InteractionHand hand, boolean quick) {
        ItemStack stack = player.getItemInHand(hand);
        player.level().addFreshEntity(new DivineRepulsionEntity(player, quick));
        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
    }

    @Override
    public void castOnArrival(ServerPlayer player, InteractionHand hand) {
        if (!player.getCooldowns().isOnCooldown(player.getItemInHand(hand)) && SwordServer.canAct(player)) {
            cast(player, hand, true);
        }
    }
}
