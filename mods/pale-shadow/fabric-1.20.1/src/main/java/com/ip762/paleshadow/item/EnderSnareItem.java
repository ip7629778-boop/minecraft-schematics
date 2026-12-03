package com.ip762.paleshadow.item;

import com.ip762.paleshadow.state.PaleRivalState;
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
 * Anchors space for 60 seconds within a 24-block radius so the Pale Rival
 * cannot Ender-Pearl away when low on health during a showdown.
 */
public class EnderSnareItem extends Item {
    public EnderSnareItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            BlockPos pos = player.blockPosition();
            PaleRivalState state = PaleRivalState.get(serverLevel);
            state.addEnderSnare(pos, serverLevel.getGameTime() + 1200L);

            if (!player.getAbilities().instabuild) {
                player.getItemInHand(hand).shrink(1);
            }

            serverLevel.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.0f, 0.75f);
            for (int i = 0; i < 24; i++) {
                double ang = (i / 24.0) * Math.PI * 2.0;
                double rx = pos.getX() + 0.5 + Math.cos(ang) * 4.5;
                double rz = pos.getZ() + 0.5 + Math.sin(ang) * 4.5;
                serverLevel.sendParticles(ParticleTypes.PORTAL, rx, pos.getY() + 0.6, rz, 4, 0.1, 0.3, 0.1, 0.05);
            }
            player.displayClientMessage(
                    Component.literal("Ender Snare deployed — Pale Rival pearl escapes blocked within 24 blocks for 60s."),
                    true
            );
            player.getCooldowns().addCooldown(this, 60);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
