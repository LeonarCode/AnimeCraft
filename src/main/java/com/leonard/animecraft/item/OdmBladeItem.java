package com.leonard.animecraft.item;

import com.leonard.animecraft.gear.GearServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Espada ng Vertical Gear. Lumalabas lang sa kamay habang suot ang gear; hindi ito totoong item. */
public class OdmBladeItem extends Item {
    public OdmBladeItem(Properties properties) {
        super(properties);
    }

    /** Sa server ang raycast at pagkabit. CONSUME para hindi na subukan ang kabilang kamay. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer) {
            GearServer.fire(serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Totoong slots lang ang tumatawag nito, kaya anumang espadang napunta sa player (hal. /give) ay
     * binubura. Ang Sky Corps ay totoong may hawak nito, kaya hindi ginagalaw ang sa mob.
     */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        if (owner instanceof Player) {
            stack.setCount(0);
        }
    }
}
