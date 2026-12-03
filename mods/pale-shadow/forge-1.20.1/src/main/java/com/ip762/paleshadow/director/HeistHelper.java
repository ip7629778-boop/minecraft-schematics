package com.ip762.paleshadow.director;

import com.ip762.paleshadow.item.TrackerCompassItem;
import com.ip762.paleshadow.registry.ModBlocks;
import com.ip762.paleshadow.registry.ModItems;
import com.ip762.paleshadow.state.PaleRivalState;
import com.ip762.paleshadow.world.EnclaveBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared stealth-heist logic:
 * - Steals high-value items from unlocked chests AND valuable ground drops
 * - Supports long-range raids on remembered base chests even while the player is far away exploring
 * - Respects Ward Locks & Decoy Trap Chests
 * - Leaves cheeky troll Calling Cards + dark-ash escape trails pointing toward the Hollow Enclave
 */
public final class HeistHelper {
    private static final String[] TROLL_NOTES = {
            "Thanks for mining these for me. Saved me 20 minutes.",
            "Nice chest organization. Very easy to rob.",
            "Your valuables look way better in our vault. Come cry about it.",
            "Left your cobblestone behind — even shadows have standards.",
            "Knock knock. Nobody was home, so I helped myself.",
            "Skill issue? Chest Ward Locks exist, you know.",
            "Borrowed your best loot. Come raid our village if you dare.",
            "We watched you leave for exploring. Easy pickings."
    };

    private HeistHelper() {
    }

    /**
     * Allows Pale Shadow raiders (Pale Rival & Night Pilferer) to silently open
     * ANY door in their path — including Wooden, Copper, AND Iron doors!
     */
    public static void tryBreachNearbyDoor(ServerLevel level, Mob raider) {
        BlockPos origin = raider.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState bs = level.getBlockState(cursor);
                    if (bs.getBlock() instanceof DoorBlock door && !door.isOpen(bs)) {
                        door.setOpen(raider, level, bs, cursor, true);
                        level.sendParticles(ParticleTypes.SMOKE, cursor.getX() + 0.5, cursor.getY() + 0.8, cursor.getZ() + 0.5, 6, 0.2, 0.4, 0.2, 0.01);
                        level.playSound(null, cursor, SoundEvents.IRON_DOOR_OPEN, SoundSource.HOSTILE, 0.55f, 0.7f);
                        return;
                    }
                }
            }
        }
    }

    /**
     * Quietly scans containers near a player/base so the Rival remembers
     * where your chests are for future long-range raids while you're exploring.
     */
    public static void scanAndRememberBaseChests(ServerLevel level, PaleRivalState state, BlockPos center, int radius) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -radius; dz <= radius; dz += 2) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).is(ModBlocks.DECOY_CHEST.get())) {
                        state.rememberBaseChest(cursor.immutable());
                        continue;
                    }
                    BlockEntity be = level.getBlockEntity(cursor);
                    if (be instanceof RandomizableContainerBlockEntity container && !container.isEmpty()) {
                        state.rememberBaseChest(cursor.immutable());
                    }
                }
            }
        }
    }

    public static BlockPos findNearbyLootTarget(ServerLevel level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).is(ModBlocks.DECOY_CHEST.get())) {
                        double d = cursor.distSqr(center);
                        if (d < bestDist * 1.5) {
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
     * Snatches high-value dropped items lying on the ground near a sneaking raider.
     */
    public static int snatchNearbyDroppedItems(ServerLevel level, Mob raider, double radius) {
        PaleRivalState state = PaleRivalState.get(level);
        AABB box = raider.getBoundingBox().inflate(radius);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, box);
        int snatched = 0;
        for (ItemEntity drop : drops) {
            if (!drop.isAlive() || drop.getItem().isEmpty()) continue;
            ItemStack stack = drop.getItem();
            if (stack.is(ModItems.CALLING_CARD.get()) || stack.is(ModItems.PALE_MASK.get())) continue;
            if (scoreValue(stack) < 40) continue; // Only rob genuinely valuable drops

            state.addStolenItem(stack.copy());
            level.sendParticles(ParticleTypes.SMOKE, drop.getX(), drop.getY() + 0.2, drop.getZ(), 10, 0.2, 0.2, 0.2, 0.02);
            drop.discard();
            snatched++;
            if (snatched >= 3) break;
        }
        if (snatched > 0) {
            EnclaveBuilder.syncVaultContents(level, state);
            notifyNearestPlayer(level, raider.blockPosition(),
                    "[Pale Shadow] A creeping shadow snatched your dropped valuables right off the ground!");
        }
        return snatched;
    }

    /**
     * Executes a true long-range stealth raid against one of the player's remembered
     * base chests even while the player is far away exploring or hunting!
     */
    public static boolean executeRemoteBaseRaid(ServerLevel level, PaleRivalState state) {
        List<Long> candidates = new ArrayList<>(state.getKnownBaseChests());
        if (candidates.isEmpty() && state.getBasePos() != null) {
            // Load base chunk momentarily to search for chests around bed/base
            BlockPos base = state.getBasePos();
            level.getChunkAt(base);
            BlockPos found = findNearbyLootTarget(level, base, 18);
            if (found != null) {
                state.rememberBaseChest(found);
                candidates.add(found.asLong());
            }
        }
        if (candidates.isEmpty()) return false;

        // Prioritize Decoy Chests first, then chests closest to the player's current active base!
        BlockPos activeBase = state.getBasePos();
        candidates.sort((a, b) -> {
            BlockPos pa = BlockPos.of(a);
            BlockPos pb = BlockPos.of(b);
            boolean da = state.isDecoyChest(pa);
            boolean db = state.isDecoyChest(pb);
            if (da != db) return Boolean.compare(db, da);
            if (activeBase != null) {
                return Double.compare(pa.distSqr(activeBase), pb.distSqr(activeBase));
            }
            return 0;
        });

        for (long packed : candidates) {
            BlockPos pos = BlockPos.of(packed);
            level.getChunkAt(pos); // Ensure chunk is loaded cleanly for the raid check

            if (level.getBlockState(pos).is(ModBlocks.DECOY_CHEST.get()) || state.isDecoyChest(pos)) {
                level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.5f, 0.8f);
                notifyAllPlayers(level,
                        "[Pale Shadow] Your Decoy Trap Chest at " + pos.toShortString()
                                + " just went off while you were away — a raider backed off empty-handed!");
                state.setLastHeistTick(level.getGameTime(), level.getDayTime());
                return true;
            }

            if (state.isWardedChest(pos)) {
                notifyAllPlayers(level,
                        "[Pale Shadow] A Ward Lock at your base (" + pos.toShortString()
                                + ") repelled a shadow raid while you were away!");
                continue;
            }

            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof Container container) || container.isEmpty()) {
                state.forgetBaseChest(pos);
                continue;
            }

            if (lootContainer(level, state, pos, container, Math.min(3, 1 + state.getTier()))) {
                notifyAllPlayers(level,
                        "[Pale Shadow] While you were out exploring, " + state.getRivalName()
                                + " raided your base chest at " + pos.toShortString()
                                + " and left a note behind...");
                return true;
            }
        }
        return false;
    }

    /**
     * Executes a live in-world raid attempt by a physical Pale Rival or Night Pilferer.
     */
    public static boolean attemptHeistAt(ServerLevel level, Mob raider, BlockPos targetPos, int maxStacks) {
        PaleRivalState state = PaleRivalState.get(level);

        if (level.getBlockState(targetPos).is(ModBlocks.DECOY_CHEST.get()) || state.isDecoyChest(targetPos)) {
            triggerDecoyTrap(level, raider, targetPos);
            return true;
        }

        if (state.isWardedChest(targetPos)) {
            level.playSound(null, targetPos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.4f, 0.7f);
            level.sendParticles(ParticleTypes.ENCHANT, targetPos.getX() + 0.5, targetPos.getY() + 1.1, targetPos.getZ() + 0.5, 22, 0.4, 0.4, 0.4, 0.08);
            notifyNearestPlayer(level, targetPos,
                    "[Pale Shadow] A Chest Ward Lock chimed at " + targetPos.toShortString() + " — the raider was repelled!");
            return true;
        }

        BlockEntity be = level.getBlockEntity(targetPos);
        if (!(be instanceof Container container)) {
            return false;
        }

        boolean success = lootContainer(level, state, targetPos, container, maxStacks);
        if (success) {
            level.playSound(null, targetPos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.7f, 0.65f);
            notifyNearestPlayer(level, targetPos,
                    "[Pale Shadow] Something crept through your chests and left a troll note behind...");
        }
        return success;
    }

    private static boolean lootContainer(ServerLevel level, PaleRivalState state, BlockPos targetPos, Container container, int maxStacks) {
        List<Integer> rankedSlots = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && !stack.is(ModItems.CALLING_CARD.get()) && !stack.is(ModItems.PALE_MASK.get())) {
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

        ItemStack card = createCallingCard(state, targetPos, enclavePos, level.random.nextInt(TROLL_NOTES.length));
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

        state.recordHeistCompleted(level.getGameTime(), level.getDayTime());
        EnclaveBuilder.syncVaultContents(level, state);
        spawnEscapeTrail(level, targetPos, enclavePos);
        return true;
    }

    public static ItemStack createCallingCard(PaleRivalState state, BlockPos fromPos, BlockPos enclavePos, int tauntIdx) {
        ItemStack card = new ItemStack(ModItems.CALLING_CARD.get());
        String dirHint = "Unknown shadow";
        if (enclavePos != null) {
            int dx = enclavePos.getX() - fromPos.getX();
            int dz = enclavePos.getZ() - fromPos.getZ();
            dirHint = TrackerCompassItem.cardinalDirection(dx, dz) + " beyond the dark treeline";
        }
        String taunt = TROLL_NOTES[Math.abs(tauntIdx) % TROLL_NOTES.length];
        card.setHoverName(Component.literal("Looted Note — " + state.getRivalName()).withStyle(ChatFormatting.GOLD));
        CompoundTag display = card.getOrCreateTagElement("display");
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("\"" + taunt + "\"").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("Trail leads: " + dirHint).withStyle(ChatFormatting.AQUA))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("Craft with a Compass to track their dark village.").withStyle(ChatFormatting.DARK_GRAY))));
        display.put("Lore", lore);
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

    private static void notifyAllPlayers(ServerLevel level, String msg) {
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD));
        }
    }

    public static int scoreValue(ItemStack stack) {
        if (stack.is(Items.NETHERITE_INGOT) || stack.is(Items.NETHERITE_SCRAP) || stack.is(Items.NETHERITE_SWORD) || stack.is(Items.NETHERITE_PICKAXE)) return 100;
        if (stack.is(Items.DIAMOND) || stack.is(Items.DIAMOND_BLOCK) || stack.is(Items.DIAMOND_SWORD) || stack.is(Items.DIAMOND_PICKAXE) || stack.is(Items.DIAMOND_CHESTPLATE)) return 90;
        if (stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.is(Items.TOTEM_OF_UNDYING) || stack.is(Items.ENCHANTED_BOOK) || stack.is(Items.GOLDEN_APPLE)) return 85;
        if (stack.is(Items.EMERALD) || stack.is(Items.GOLD_INGOT) || stack.is(Items.IRON_INGOT) || stack.is(Items.IRON_SWORD)) return 65;
        if (stack.is(Items.ENDER_PEARL) || stack.is(Items.BLAZE_ROD) || stack.is(Items.AMETHYST_SHARD) || stack.is(Items.ECHO_SHARD)) return 60;
        if (stack.isEnchanted()) return 80;
        return 20;
    }
}
