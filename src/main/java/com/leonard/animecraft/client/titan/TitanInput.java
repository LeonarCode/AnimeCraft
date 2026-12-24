package com.leonard.animecraft.client.titan;

import com.leonard.animecraft.titan.TitanCommandPayload;
import com.leonard.animecraft.titan.TitanShift;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.player.Player;

/** Mga utos ng titan mula sa mouse (TitanAttackMixin) at G (GearInput). Server ang nagpapatupad ng cooldown. */
public final class TitanInput {
    private TitanInput() {
    }

    /** True kapag titan ang player, kaya hindi na dapat ituloy ang karaniwang gawa ng pindot. */
    public static boolean command(Player player, int command) {
        if (player == null || !TitanShift.isShifted(player)) {
            return false;
        }
        ClientPlayNetworking.send(new TitanCommandPayload(command));
        return true;
    }
}
