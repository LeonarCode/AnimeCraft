package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.DuskLanceEntity;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * "Dusk Lance": hawakan ang right-click para pagsalpukin ang dalawang talim ng kristal,
 * bitawan para pumutok. Nasa DuskLanceEntity ang buong takbo.
 */
public class DuskLanceItem extends Item implements ArrivalCast {
    public DuskLanceItem(Properties properties) {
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
            level.addFreshEntity(new DuskLanceEntity(serverPlayer, hand, false));
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    /** Hanggang kailan man hawakan; ang pagbitaw ang magpapaputok. */
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void castOnArrival(ServerPlayer player, InteractionHand hand) {
        if (!player.getCooldowns().isOnCooldown(player.getItemInHand(hand)) && SwordServer.canAct(player)) {
            player.level().addFreshEntity(new DuskLanceEntity(player, hand, true));
        }
    }
}
