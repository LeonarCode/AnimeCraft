package com.leonard.animecraft.item;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.ShadowCloneEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Walang cooldown: bawat right click ay isang clone na tumatagal ng 30 segundo. */
public final class ShadowCloneItem extends Item {
    private static final int MAX_CLONES = 20; // proteksyon sa lag; ang pinakaluma ang pinapalitan

    public ShadowCloneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer owner)) {
            return InteractionResult.SUCCESS;
        }
        List<ShadowCloneEntity> clones = new ArrayList<>(serverLevel.getEntities(ModEntityTypes.SHADOW_CLONE,
                clone -> clone.isAlive() && owner.getUUID().equals(clone.getOwnerUUID())));
        clones.sort(Comparator.comparingInt(ShadowCloneEntity::getId));
        for (int i = 0; i <= clones.size() - MAX_CLONES; i++) {
            clones.get(i).vanish(serverLevel);
        }

        ShadowCloneEntity clone = new ShadowCloneEntity(ModEntityTypes.SHADOW_CLONE, serverLevel);
        clone.setOwner(owner);
        place(serverLevel, clone, owner);
        serverLevel.addFreshEntity(clone);

        serverLevel.sendParticles(ParticleTypes.POOF, clone.getX(), clone.getY() + 1, clone.getZ(), 25, 0.3, 0.5, 0.3, 0.03);
        serverLevel.sendParticles(ParticleTypes.CLOUD, clone.getX(), clone.getY() + 1, clone.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        serverLevel.playSound(null, clone.getX(), clone.getY(), clone.getZ(),
                SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 0.6F, 1.6F);
        return InteractionResult.SUCCESS;
    }

    /** Sa bakanteng puwesto sa paligid ng may-ari; sa mismong kinatatayuan niya kung masikip. */
    private static void place(ServerLevel level, ShadowCloneEntity clone, Player owner) {
        float yaw = owner.getYRot();
        clone.setYRot(yaw);
        clone.setYHeadRot(yaw);
        clone.setYBodyRot(yaw);
        for (int i = 0; i < 12; i++) {
            double angle = owner.getRandom().nextDouble() * Math.PI * 2;
            double distance = 1.3 + owner.getRandom().nextDouble() * 1.2;
            Vec3 spot = owner.position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            clone.setPos(spot);
            if (level.noCollision(clone) && clone.hasLineOfSight(owner)) {
                return;
            }
        }
        clone.setPos(owner.position());
    }
}
