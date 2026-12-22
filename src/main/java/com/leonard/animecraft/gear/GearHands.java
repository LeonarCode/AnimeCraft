package com.leonard.animecraft.gear;

import com.leonard.animecraft.item.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/**
 * Naka-lock ang dalawang kamay sa espada habang suot ang Vertical Gear. "Virtual" ang mga
 * espada: tingnan ang LivingEntityHandsMixin. Hindi ginagalaw ang totoong inventory, kaya
 * walang item na mawawala o madodoble kahit mamatay o mag-crash.
 */
public final class GearHands {
    private GearHands() {
    }

    public static boolean isWearing(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.VERTICAL_GEAR);
    }
}
