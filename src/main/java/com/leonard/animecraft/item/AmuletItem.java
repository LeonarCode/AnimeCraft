package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.MagicSpellEntity;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Amulet ng isang elemento: salamangka ng Guild Mage sa kamay ng player. Pindot = mabilis na bira;
 * hawakan hanggang mabuo ang malaking circle = dakilang salamangka. May biyaya rin habang hawak sa alinmang kamay.
 */
public final class AmuletItem extends Item implements ArrivalCast {
    public static final int GREAT_TICKS = 20;
    private static final int COOLDOWN = 12;
    private static final int GREAT_COOLDOWN = 60;
    private static final int BLESSING_TICKS = 60;

    public final MagicElement element;

    public AmuletItem(MagicElement element, Properties properties) {
        super(properties);
        this.element = element;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))
                || player instanceof ServerPlayer serverPlayer && !SwordServer.canAct(serverPlayer)) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        level.playSound(player, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
        return InteractionResult.CONSUME;
    }

    /** Hanggang kailan man hawakan; ang pagbitaw ang bumibira. */
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int left) {
        if (getUseDuration(stack, entity) - left == GREAT_TICKS && !level.isClientSide()) { // hudyat na buo na
            level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1, 1.6F);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int left) {
        if (entity instanceof ServerPlayer player) {
            if (!SwordServer.canAct(player)) {
                return false;
            }
            cast(player, getUseDuration(stack, entity) - left >= GREAT_TICKS);
        }
        return true;
    }

    private void cast(ServerPlayer player, boolean great) {
        player.level().addFreshEntity(new MagicSpellEntity(player.level(), player, element, great));
        for (Item amulet : ModItems.AMULETS) { // iisang pahinga, para hindi mapabilis sa pagpapalit ng amulet
            player.getCooldowns().addCooldown(new ItemStack(amulet), great ? GREAT_COOLDOWN : COOLDOWN);
        }
    }

    @Override
    public void castOnArrival(ServerPlayer player, InteractionHand hand) {
        if (!player.getCooldowns().isOnCooldown(player.getItemInHand(hand)) && SwordServer.canAct(player)) {
            cast(player, false);
        }
    }

    private Holder<MobEffect> blessing() {
        return switch (element) {
            case FIRE -> MobEffects.FIRE_RESISTANCE;
            case ICE -> MobEffects.RESISTANCE;
            case WIND -> MobEffects.JUMP_BOOST;
            case WATER -> MobEffects.WATER_BREATHING;
            case EARTH -> MobEffects.HASTE;
            case LIGHTNING -> MobEffects.SPEED;
        };
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (entity instanceof LivingEntity living && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)
                && entity.tickCount % 20 == 0) {
            living.addEffect(new MobEffectInstance(blessing(), BLESSING_TICKS, element == MagicElement.WIND ? 1 : 0, true, false));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.animecraft.amulet.cast").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("tooltip.animecraft.amulet.blessing", Component.translatable(blessing().value().getDescriptionId()))
                .withStyle(ChatFormatting.BLUE));
    }
}
