package com.leonard.animecraft.item;

import com.leonard.animecraft.titan.TitanShift;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Right-click: kakagatin ang kamay, tatama ang kidlat, at magiging titan ang player. Nasa TitanShift ang lahat ng tuntunin. */
public final class ShifterRingItem extends Item {
    public ShifterRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME; // sariling pose ang pagkagat, hindi ang karaniwang wasiwas
        }
        return TitanShift.bite(serverPlayer) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }
}
