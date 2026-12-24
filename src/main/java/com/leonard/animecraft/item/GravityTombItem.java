package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.GravityTombEntity;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** "Gravity Tomb" (konsepto: Chibaku Tensei). Nasa GravityTombEntity ang buong takbo. */
public class GravityTombItem extends Item {
    private static final double RANGE = 24;
    private static final int COOLDOWN_TICKS = 300;

    public GravityTombItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) {
            return InteractionResult.FAIL;
        }
        if (!(player instanceof ServerPlayer caster)) {
            return InteractionResult.CONSUME;
        }
        if (!SwordServer.canAct(caster) || !cast(caster)) {
            return InteractionResult.FAIL; // walang tinamaan: hindi masasayang ang cooldown
        }
        caster.getCooldowns().addCooldown(caster.getItemInHand(hand), COOLDOWN_TICKS);
        return InteractionResult.CONSUME;
    }

    private static boolean cast(ServerPlayer caster) {
        LivingEntity target = EyeAim.target(caster, RANGE, victim -> true);
        if (target == null) {
            return false;
        }
        caster.level().addFreshEntity(new GravityTombEntity(caster, target));
        return true;
    }
}
