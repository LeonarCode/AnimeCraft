package com.leonard.animecraft.entity.dragon;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Anim na elemento; bawat isa ay may sariling anyo, tirahan at paboritong pagkain. */
public enum DragonElement {
    FIRE(Items.BLAZE_ROD, 14, 0.24F, 1.0F),
    WIND(Items.BREEZE_ROD, 14, 0.3F, 1.25F),
    WATER(Items.NAUTILUS_SHELL, 22, 0.04F, 0.8F),
    EARTH(Items.GOLDEN_CARROT, 0, 0, 0.5F),
    ICE(Items.BLUE_ICE, 13, 0.24F, 1.4F),
    LIGHTNING(Items.AMETHYST_SHARD, 0, 0, 1.6F);

    /** Pampaamo at pampagaling. */
    public final Item food;
    /** Abot ng buga sa blocks; 0 kapag walang buga. */
    public final double breathRange;
    /** Paglapad ng buga sa bawat block ng layo. */
    public final float breathSpread;
    public final float voice;

    DragonElement(Item food, double breathRange, float breathSpread, float voice) {
        this.food = food;
        this.breathRange = breathRange;
        this.breathSpread = breathSpread;
        this.voice = voice;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT) + "_dragon";
    }
}
