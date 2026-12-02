package com.ip762.paleshadow.director;

import com.ip762.paleshadow.item.TrackerCompassItem;
import com.ip762.paleshadow.registry.ModBlocks;
import com.ip762.paleshadow.registry.ModItems;
import com.ip762.paleshadow.state.PaleRivalState;
import com.ip762.paleshadow.world.EnclaveBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared stealth-heist logic: fair loot scoring (1-3 items max),
 * zero block destruction, Calling Card notes, ash footprints, Ward Lock checks,
 * and Decoy Trap Chest reactions.
 */
public final class HeistHelper {
    private static final String[] TAUNTS = {
            "Your locks are thin. Come claim what is yours.",
            "Left your lantern burning. Thanks for the supplies.",
            "Follow the ash if you want these back.",
            "We watched you mine these. Now they rest in the Hollow.",
            "Bring better steel next time you visit our village."
    };

    private HeistHelper() {
    }

    public static BlockPos findNearbyLootTarget(ServerLevel level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).is(ModBlocks.DECOY_CHEST)) {
                        double d = cursor.distSqr(center);
                        // Decoy chests deliberately lure raiders first!
                        if (d < bestDist * 1.4) {
                            bestDist = d * 0.5;
                            best = cursor.immutable();
                        }
                        continue;
                    }
                    BlockEntity be = level.getBlockEntity(cursor);
                    if (be instanceof RandomizableContainerBlockEntity container && !container.isEmpty()) {
                        double d = cursor.distSqr(center);
                        if (d < bestDist) {
                            bestDist = d;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    /**
     * Executes a single fair raid attempt on the target block position.
     * Returns true if the heist resolved (looted, blocked by ward, or decoy sprung).
     */
    public static boolean attemptHeistAt(ServerLevel level, Mob raider, BlockPos targetPos, int maxStacks) {
        PaleRivalState state = PaleRivalState.get(level);

        // 1. Check Decoy Trap Chest first
        if (level.getBlockState(targetPos).is(ModBlocks.DECOY_CHEST) || state.isDecoyChest(targetPos)) {
            triggerDecoyTrap(level, raider, targetPos);
            return true;
        }

        // 2. Check Ward Lock protection
        if (state.isWardedChest(targetPos)) {
            level.playSound(null, targetPos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.4f, 0.7f);
            level.sendParticles(ParticleTypes.ENCHANT, targetPos.getX() + 0.5, targetPos.getY() + 1.1, targetPos.getZ() + 0.5, 22, 0.4, 0.4, 0.4, 0.08);
            notifyNearestPlayer(level, targetPos,
                    "[Pale Shadow] A Chest Ward Lock chimed at " + targetPos.toShortString() + " — a raider was repelled!");
            return true;
        }

        // 3. Loot 1..maxStacks valuable items from container (zero permanent deletion)
        BlockEntity be = level.getBlockEntity(targetPos);
        if (!(be instanceof Container container)) {
            return false;
        }

        List<Integer> rankedSlots = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && !stack.is(ModItems.CALLING_CARD) && !stack.is(ModItems.PALE_MASK)) {
                rankedSlots.add(i);
            }
        }
        if (rankedSlots.isEmpty()) return false;

        rankedSlots.sort(Comparator.comparingInt((Integer slot) -> scoreValue(container.getItem(slot))).reversed());

        BlockPos enclavePos = state.getEnclavePos();
        if (enclavePos == null) {
            BlockPos origin = state.getBasePos() != null ? state.getBasePos() : targetPos;
            enclavePos = EnclaveBuilder.ensureEnclaveExists(level, state, origin);
        }

        int stolenCount = 0;
        int firstEmptiedSlot = -1;
        for (int slot : rankedSlots) {
            if (stolenCount >= maxStacks) break;
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) continue;

            // Fair rule: take at most half of large resource stacks (up to 16), or 1 single tool/armor piece
            int takeAmount = stack.getMaxStackSize() == 1 ? 1 : Math.max(1, Math.min(16, (stack.getCount() + 1) / 2));
            ItemStack taken = container.removeItem(slot, takeAmount);
            if (!taken.isEmpty()) {
                state.addStolenItem(taken);
                stolenCount++;
                if (firstEmptiedSlot == -1 && container.getItem(slot).isEmpty()) {
                    firstEmptiedSlot = slot;
                }
            }
        }

        if (stolenCount <= 0) return false;

        // Leave Calling Card with directional clue inside the looted chest
        ItemStack card = createCallingCard(state, targetPos, enclavePos, level.random.nextInt(TAUNTS.length));
        if (firstEmptiedSlot != -1) {
            container.setItem(firstEmptiedSlot, card);
        } else {
            for (int i = 0; i < container.getContainerSize(); i++) {
                if (container.getItem(i).isEmpty()) {
                    container.setItem(i, card);
                    break;
                }
            }
        }
        container.setChanged();

        state.recordHeistCompleted(level.getGameTime());
        EnclaveBuilder.syncVaultContents(level, state);

        // Leave eerie dark-ash footprint trail leading out toward the Hollow Enclave
        spawnEscapeTrail(level, targetPos, enclavePos);

        level.playSound(null, targetPos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.7f, 0.65f);
        notifyNearestPlayer(level, targetPos,
                "[Pale Shadow] Something crept through your base while you weren't looking... check your chests.");
        return true;
    }

    public static ItemStack createCallingCard(PaleRivalState state, BlockPos fromPos, BlockPos enclavePos, int tauntIdx) {
        ItemStack card = new ItemStack(ModItems.CALLING_CARD);
        String dirHint = "Unknown shadow";
        if (enclavePos != null) {
            int dx = enclavePos.getX() - fromPos.getX();
            int dz = enclavePos.getZ() - fromPos.getZ();
            dirHint = TrackerCompassItem.cardinalDirection(dx, dz) + " beyond the dark treeline";
        }
        String taunt = TAUNTS[Math.abs(tauntIdx) % TAUNTS.length];
        card.set(DataComponents.CUSTOM_NAME,
                Component.literal("Calling Card — " + state.getRivalName()).withStyle(ChatFormatting.GOLD));
        card.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("\"" + taunt + "\"").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                Component.literal("Trail leads: " + dirHint).withStyle(ChatFormatting.AQUA),
                Component.literal("Craft with a Compass to track the Hollow Enclave.").withStyle(ChatFormatting.DARK_GRAY)
        )));
        return card;
    }

    private static void triggerDecoyTrap(ServerLevel level, Mob raider, BlockPos pos) {
        raider.addEffect(new MobEffectInstance(MobEffects.GLOWING, 3600, 0));
        raider.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.8f, 0.85f);
        level.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 45, 0.9, 0.9, 0.9, 0.12);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, raider.getX(), raider.getY() + 1.0, raider.getZ(), 25, 0.5, 0.8, 0.5, 0.06);
        notifyNearestPlayer(level, pos,
                "[Pale Shadow] DECOY TRAP SPRUNG at " + pos.toShortString() + "! The raider is marked with Glowing!");
    }

    private static void spawnEscapeTrail(ServerLevel level, BlockPos start, BlockPos enclavePos) {
        double dx = enclavePos != null ? enclavePos.getX() - start.getX() : 1.0;
        double dz = enclavePos != null ? enclavePos.getZ() - start.getZ() : 0.0;
        double len = Math.max(1.0, Math.hypot(dx, dz));
        double nx = dx / len;
        double nz = dz / len;

        for (int step = 2; step <= 26; step += 2) {
            double px = start.getX() + 0.5 + nx * step;
            double pz = start.getZ() + 0.5 + nz * step;
            double py = start.getY() + 0.25;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, px, py, pz, 3, 0.18, 0.08, 0.18, 0.01);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py + 0.1, pz, 1, 0.08, 0.05, 0.08, 0.005);
        }
    }

    private static void notifyNearestPlayer(ServerLevel level, BlockPos pos, String msg) {
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(pos, 512.0)) {
                player.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private static int scoreValue(ItemStack stack) {
        if (stack.is(Items.NETHERITE_INGOT) || stack.is(Items.NETHERITE_SCRAP) || stack.is(Items.NETHERITE_SWORD)) return 100;
        if (stack.is(Items.DIAMOND) || stack.is(Items.DIAMOND_BLOCK) || stack.is(Items.DIAMOND_SWORD) || stack.is(Items.DIAMOND_PICKAXE)) return 90;
        if (stack.is(Items.ENCHANTED_BOOK) || stack.is(Items.TOTEM_OF_UNDYING) || stack.is(Items.GOLDEN_APPLE)) return 85;
        if (stack.is(Items.EMERALD) || stack.is(Items.GOLD_INGOT) || stack.is(Items.IRON_INGOT)) return 65;
        if (stack.is(Items.ENDER_PEARL) || stack.is(Items.BLAZE_ROD) || stack.is(Items.AMETHYST_SHARD)) return 60;
        if (stack.isEnchanted()) return 80;
        return 20;
    }
}
