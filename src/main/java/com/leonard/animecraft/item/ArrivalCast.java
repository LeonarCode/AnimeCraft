package com.leonard.animecraft.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/** Teknik na may pag-iipon pero handa na agad kapag dumating ang player gamit ang Twin Fang Kunai. */
public interface ArrivalCast {
    void castOnArrival(ServerPlayer player, InteractionHand hand);
}
