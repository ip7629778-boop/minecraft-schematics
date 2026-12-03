package com.ip762.paleshadow.block;

import com.ip762.paleshadow.state.PaleRivalState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Looks like a dark-iron bound loot chest. When the Pale Rival or a Night Pilferer
 * tries to raid it, it erupts in glowing tracking powder and alerts the player.
 */
public class DecoyChestBlock extends Block {
    public DecoyChestBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel) {
            PaleRivalState.get(serverLevel).addDecoyChest(pos);
            if (placer instanceof Player player) {
                player.displayClientMessage(
                        Component.literal("Decoy Trap Chest armed — any Pale Shadow raider touching it will be marked."),
                        true
                );
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            PaleRivalState.get(serverLevel).removeDecoyChest(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.5f, 1.3f);
            player.displayClientMessage(
                    Component.literal("Decoy Chest is armed and waiting for a Pale Shadow heist."),
                    true
            );
        }
        return InteractionResult.SUCCESS;
    }
}
