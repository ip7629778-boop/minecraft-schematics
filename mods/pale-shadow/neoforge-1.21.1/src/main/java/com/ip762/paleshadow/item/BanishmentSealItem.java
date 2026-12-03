package com.ip762.paleshadow.item;

import com.ip762.paleshadow.state.PaleRivalState;
import com.ip762.paleshadow.state.RivalPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Crafted using the Pale Mask trophy dropped by the Rival.
 * Permanently banishes the Pale Shadow bloodline from the world (reversible via /paleshadow reset).
 */
public class BanishmentSealItem extends Item {
    public BanishmentSealItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            PaleRivalState state = PaleRivalState.get(serverLevel);
            if (state.getPhase() == RivalPhase.BANISHED) {
                player.displayClientMessage(Component.literal("The Pale Shadow is already permanently banished in this world."), true);
                return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
            }

            state.banishPermanently();
            if (!player.getAbilities().instabuild) {
                player.getItemInHand(hand).shrink(1);
            }

            BlockPos pos = player.blockPosition();
            serverLevel.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.6f);
            serverLevel.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 40, 0.8, 1.0, 0.8, 0.05);
            player.displayClientMessage(
                    Component.literal("[Pale Shadow] The Seal shatters in pale flame. The Hollow Enclave goes silent — no Rival will rise again."),
                    false
            );
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
