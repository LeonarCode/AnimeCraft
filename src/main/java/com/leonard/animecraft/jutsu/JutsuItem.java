package com.leonard.animecraft.jutsu;

import com.leonard.animecraft.item.ArrivalCast;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Right-click: iipunin sa palad ang teknik saka bibitawan. Nasa JutsuServer ang buong takbo. */
public class JutsuItem extends Item implements ArrivalCast {
    private static final int ARRIVAL_WINDUP = 2;
    private final Jutsu jutsu;

    public JutsuItem(Jutsu jutsu, Properties properties) {
        super(properties);
        this.jutsu = jutsu;
    }

    public Jutsu jutsu() {
        return jutsu;
    }

    /** CONSUME: ang pose ng teknik ang galaw ng kamay, hindi ang karaniwang swing. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) {
            return InteractionResult.FAIL;
        }
        return !(player instanceof ServerPlayer serverPlayer) || cast(serverPlayer, hand, jutsu.windup)
                ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    /** Pagdating gamit ang kunai: nabuo na ito habang nasa ere, kaya halos wala nang pag-iipon. */
    @Override
    public void castOnArrival(ServerPlayer player, InteractionHand hand) {
        if (!player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) {
            cast(player, hand, ARRIVAL_WINDUP);
        }
    }

    private boolean cast(ServerPlayer player, InteractionHand hand, int windup) {
        if (!JutsuServer.cast(player, hand, jutsu, windup)) {
            return false;
        }
        player.getCooldowns().addCooldown(player.getItemInHand(hand), jutsu.cooldown);
        return true;
    }
}
