package com.leonard.animecraft.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Espada ng Vertical Gear. Lumalabas lang sa kamay habang suot ang gear; hindi ito totoong item. */
public class OdmBladeItem extends Item {
    public OdmBladeItem(Properties properties) {
        super(properties);
    }

    /** Totoong slots lang ang tumatawag nito, kaya anumang espadang napunta roon (hal. /give) ay binubura. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        stack.setCount(0);
    }
}
