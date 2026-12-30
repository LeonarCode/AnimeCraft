package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.SupernovaEntity;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * "Supernova" ni Frieza. Hawakan ang right-click nang 5 segundo: nakataas ang isang kamay habang
 * lumalaki ang araw sa itaas (client/ki/KiVfx) at nagiging kahel ang paligid (client/SupernovaGlow).
 * Kapag buo na, kusa itong ihahagis sa tinitingnan. Mas malawak ang sira kaysa Spirit Bomb, mas mababa ang damage.
 */
public class SupernovaItem extends Item {
    public static final int CHARGE_TICKS = 100;
    private static final int COOLDOWN_TICKS = 1800; // 90 segundo

    public SupernovaItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))
                || player instanceof ServerPlayer serverPlayer && !SwordServer.canAct(serverPlayer)) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return CHARGE_TICKS;
    }

    @Override
    public void onUseTick(Level level, LivingEntity caster, ItemStack stack, int remainingUseTicks) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        int elapsed = CHARGE_TICKS - remainingUseTicks;
        float progress = (float) elapsed / CHARGE_TICKS;
        if (elapsed % 10 == 0) {
            level.playSound(null, caster.getX(), caster.getY() + 4, caster.getZ(), SoundEvents.FIRE_AMBIENT,
                    SoundSource.PLAYERS, 1 + 2 * progress, 0.6F + 0.5F * progress);
        }
        if (elapsed % 25 == 0) {
            level.playSound(null, caster.getX(), caster.getY() + 4, caster.getZ(), SoundEvents.BLAZE_AMBIENT,
                    SoundSource.PLAYERS, 1 + 2 * progress, 0.5F + 0.4F * progress);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        if (level instanceof ServerLevel && livingEntity instanceof Player player) {
            level.addFreshEntity(new SupernovaEntity(level, player, stack.copy()));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 3, 0.5F);
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        }
        return stack;
    }
}
