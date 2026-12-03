package com.ip762.paleshadow.item;

import com.ip762.paleshadow.state.PaleRivalState;
import com.ip762.paleshadow.world.EnclaveBuilder;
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
import net.minecraft.world.phys.Vec3;

/**
 * Crafted from a Compass + Calling Card. Pulses a dark-ember direction trail
 * and exact bearing/distance straight toward the Hollow Enclave dark village.
 */
public class TrackerCompassItem extends Item {
    public TrackerCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            PaleRivalState state = PaleRivalState.get(serverLevel);
            BlockPos enclave = state.getEnclavePos();
            if (enclave == null) {
                BlockPos origin = state.getBasePos() != null ? state.getBasePos() : player.blockPosition();
                enclave = EnclaveBuilder.ensureEnclaveExists(serverLevel, state, origin);
            }

            if (enclave == null) {
                player.displayClientMessage(Component.literal("The compass needle shivers — no enclave signature found yet."), true);
                return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
            }

            int dx = enclave.getX() - player.blockPosition().getX();
            int dz = enclave.getZ() - player.blockPosition().getZ();
            int dist = (int) Math.round(Math.hypot(dx, dz));
            String dir = cardinalDirection(dx, dz);

            Vec3 eye = player.getEyePosition();
            Vec3 toTarget = new Vec3(dx, 0, dz).normalize();
            for (int i = 1; i <= 10; i++) {
                Vec3 pt = eye.add(toTarget.scale(i * 0.9)).add(0, -0.25, 0);
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 2, 0.05, 0.05, 0.05, 0.01);
            }

            serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.65f);
            player.displayClientMessage(
                    Component.literal("Hollow Enclave (" + state.getRivalName() + "): " + dist + " blocks " + dir
                            + " [Tier " + Math.max(1, state.getBuiltEnclaveTier()) + "]"),
                    true
            );
            player.getCooldowns().addCooldown(this, 40);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    public static String cardinalDirection(int dx, int dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        // 0 = East, 90 = South, 180/-180 = West, -90 = North
        if (angle >= -22.5 && angle < 22.5) return "East";
        if (angle >= 22.5 && angle < 67.5) return "South-East";
        if (angle >= 67.5 && angle < 112.5) return "South";
        if (angle >= 112.5 && angle < 157.5) return "South-West";
        if (angle >= 157.5 || angle < -157.5) return "West";
        if (angle >= -157.5 && angle < -112.5) return "North-West";
        if (angle >= -112.5 && angle < -67.5) return "North";
        return "North-East";
    }
}
