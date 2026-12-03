package com.ip762.paleshadow.item;

import com.ip762.paleshadow.state.PaleRivalState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/**
 * Right-click any chest or barrel to seal it against Pale Shadow stealth heists.
 * If a raider tampers with a warded chest, an alarm chimes and blocks the theft.
 */
public class WardLockItem extends Item {
    public WardLockItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof RandomizableContainerBlockEntity)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("Use the Chest Ward Lock on a chest or barrel."), true);
            }
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel serverLevel) {
            PaleRivalState state = PaleRivalState.get(serverLevel);
            if (state.isWardedChest(pos)) {
                player.displayClientMessage(Component.literal("This container is already sealed with a Ward Lock."), true);
                return InteractionResult.SUCCESS;
            }
            state.addWardedChest(pos);
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
            serverLevel.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.9f, 1.4f);
            serverLevel.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 16, 0.35, 0.35, 0.35, 0.05);
            player.displayClientMessage(Component.literal("Container warded against Pale Shadow heists."), true);
        }
        return InteractionResult.SUCCESS;
    }
}
