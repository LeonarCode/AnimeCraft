package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.ShadowflameBurstEntity;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shadowflame Brand (konsepto: Amaterasu): sumisiklab ang itim na apoy sa mismong tinititigan, mob man o lupa. */
public class ShadowflameBrandItem extends Item {
    private static final double RANGE = 20;
    private static final int COOLDOWN_TICKS = 70;
    private static final int BURN_DURATION_TICKS = 100; // 5 segundo
    public ShadowflameBrandItem(Properties properties) {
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
        if (target != null) {
            ShadowflameEffects.apply(target, caster, BURN_DURATION_TICKS);
            caster.level().addFreshEntity(new ShadowflameBurstEntity(caster, target.position(), Math.max(1, target.getBbWidth())));
            return true;
        }
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = caster.level().clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() == HitResult.Type.MISS) {
            return false;
        }
        ShadowflameEffects.igniteArea(caster.level(), hit.getBlockPos().relative(hit.getDirection()), caster, BURN_DURATION_TICKS);
        caster.level().addFreshEntity(new ShadowflameBurstEntity(caster, hit.getLocation(), 1.5F));
        return true;
    }
}
