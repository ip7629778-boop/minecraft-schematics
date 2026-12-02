package com.ip762.paleshadow.world;

import com.ip762.paleshadow.entity.EnclaveWardenEntity;
import com.ip762.paleshadow.entity.NightPilfererEntity;
import com.ip762.paleshadow.entity.PaleRivalEntity;
import com.ip762.paleshadow.entity.ShadowScoutEntity;
import com.ip762.paleshadow.registry.ModEntities;
import com.ip762.paleshadow.state.PaleRivalState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Generates the Hollow Enclave — the Rival's eerie dark village built from
 * deepslate, dark oak, soul lanterns, lookout towers, cottages, palisade walls,
 * and a central Vault Sanctum holding 100% of every item stolen from the player.
 */
public final class EnclaveBuilder {
    private EnclaveBuilder() {
    }

    public static BlockPos ensureEnclaveExists(ServerLevel level, PaleRivalState state, BlockPos playerOrigin) {
        int desiredTier = Math.max(1, Math.min(3, state.getTier()));
        if (state.getEnclavePos() != null && state.getBuiltEnclaveTier() >= desiredTier) {
            syncVaultContents(level, state);
            return state.getEnclavePos();
        }

        BlockPos center = state.getEnclavePos();
        if (center == null) {
            center = pickSafeEnclaveSite(level, playerOrigin, level.random);
        }
        return buildEnclaveAt(level, state, center, desiredTier);
    }

    public static BlockPos buildEnclaveAt(ServerLevel level, PaleRivalState state, BlockPos rawCenter, int tier) {
        int clampedTier = Math.max(1, Math.min(3, tier));
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rawCenter.getX(), rawCenter.getZ());
        if (groundY < level.getMinY() + 10) groundY = 66;
        BlockPos center = new BlockPos(rawCenter.getX(), groundY, rawCenter.getZ());

        int radius = clampedTier == 1 ? 10 : (clampedTier == 2 ? 15 : 19);

        // 1. Level plaza & weathered deepslate / coarse-dirt streets
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > radius + 0.5) continue;

                BlockPos floor = center.offset(dx, -1, dz);
                // Fill support beneath overhangs
                for (int down = 1; down <= 5; down++) {
                    BlockPos below = floor.below(down);
                    if (level.getBlockState(below).isAir() || level.getBlockState(below).liquid()) {
                        level.setBlockAndUpdate(below, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                    }
                }
                // Clear air above plaza
                for (int up = 0; up <= 11; up++) {
                    level.setBlockAndUpdate(center.offset(dx, up, dz), Blocks.AIR.defaultBlockState());
                }

                boolean isCrossRoad = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                BlockState ground = isCrossRoad
                        ? (level.random.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState())
                        : (level.random.nextInt(3) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                level.setBlockAndUpdate(floor, ground);
            }
        }

        // 2. Central Soul Campfire & Vault Sanctum
        BlockPos vaultPos = buildVaultSanctum(level, center, clampedTier);

        // 3. Dark Village Cottages (more houses as tier rises)
        buildDarkCottage(level, center.offset(-8, 0, -6));
        buildDarkCottage(level, center.offset(5, 0, -6));
        if (clampedTier >= 2) {
            buildDarkCottage(level, center.offset(-9, 0, 5));
            buildDarkCottage(level, center.offset(6, 0, 5));
        }

        // 4. Scout Watchtowers with Soul Lanterns & Alarm Bells
        buildWatchtower(level, center.offset(-radius + 3, 0, 0));
        if (clampedTier >= 2) {
            buildWatchtower(level, center.offset(radius - 3, 0, 0));
        }

        // 5. Soul-Lantern Street Posts
        int postOffset = 4;
        placeLanternPost(level, center.offset(-postOffset, 0, -postOffset));
        placeLanternPost(level, center.offset(postOffset, 0, -postOffset));
        placeLanternPost(level, center.offset(-postOffset, 0, postOffset));
        placeLanternPost(level, center.offset(postOffset, 0, postOffset));

        // 6. Palisade Perimeter Wall (Tier 2 & Tier 3)
        if (clampedTier >= 2) {
            buildPalisade(level, center, radius, clampedTier == 3);
        }

        state.setEnclavePos(center, vaultPos, clampedTier);
        populateVaultBonusAndStolenLoot(level, state, vaultPos, clampedTier);
        populateEnclaveInhabitants(level, state, center, radius, clampedTier);
        return center;
    }

    private static BlockPos buildVaultSanctum(ServerLevel level, BlockPos center, int tier) {
        // 5x5 central obsidian-trimmed deepslate sanctum with open arched entrance on south
        int h = tier == 3 ? 6 : 5;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                boolean door = dz == 2 && dx == 0;

                level.setBlockAndUpdate(center.offset(dx, -1, dz), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                for (int y = 0; y < h; y++) {
                    BlockPos p = center.offset(dx, y, dz);
                    if (corner) {
                        level.setBlockAndUpdate(p, tier == 3 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.DARK_OAK_LOG.defaultBlockState());
                    } else if (edge) {
                        if (door && y < 3) {
                            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                        } else if (y == 2 && Math.abs(dx) <= 1 && dz == -2) {
                            level.setBlockAndUpdate(p, Blocks.IRON_BARS.defaultBlockState());
                        } else {
                            level.setBlockAndUpdate(p, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                        }
                    }
                }
                level.setBlockAndUpdate(center.offset(dx, h, dz), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
            }
        }

        // Soul campfire on sanctum roof so players can spot the dark plume from afar
        level.setBlockAndUpdate(center.offset(0, h + 1, 0), Blocks.SOUL_CAMPFIRE.defaultBlockState());
        level.setBlockAndUpdate(center.offset(-1, 3, 1), Blocks.SOUL_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(center.offset(1, 3, 1), Blocks.SOUL_LANTERN.defaultBlockState());

        // Central Vault Chest holding stolen player items + enclave treasure
        BlockPos vaultChestPos = center.offset(0, 0, -1);
        level.setBlockAndUpdate(vaultChestPos, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(center.offset(0, 0, 0), Blocks.BLACK_CARPET.defaultBlockState());
        return vaultChestPos;
    }

    private static void buildDarkCottage(ServerLevel level, BlockPos origin) {
        for (int dx = 0; dx <= 4; dx++) {
            for (int dz = 0; dz <= 4; dz++) {
                boolean edge = dx == 0 || dx == 4 || dz == 0 || dz == 4;
                boolean corner = (dx == 0 || dx == 4) && (dz == 0 || dz == 4);
                boolean door = dz == 4 && dx == 2;

                level.setBlockAndUpdate(origin.offset(dx, -1, dz), Blocks.DARK_OAK_PLANKS.defaultBlockState());
                for (int y = 0; y <= 3; y++) {
                    BlockPos p = origin.offset(dx, y, dz);
                    if (corner) {
                        level.setBlockAndUpdate(p, Blocks.DARK_OAK_LOG.defaultBlockState());
                    } else if (edge) {
                        if (door && y < 2) {
                            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                        } else if (y == 1 && (dx == 2 || dz == 2) && !door) {
                            level.setBlockAndUpdate(p, Blocks.IRON_BARS.defaultBlockState());
                        } else {
                            level.setBlockAndUpdate(p, y == 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                        }
                    }
                }
                level.setBlockAndUpdate(origin.offset(dx, 4, dz), Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(origin.offset(1, 0, 1), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(3, 0, 1), Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(2, 2, 2), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    private static void buildWatchtower(ServerLevel level, BlockPos base) {
        for (int y = 0; y <= 7; y++) {
            level.setBlockAndUpdate(base.offset(-1, y, -1), Blocks.DARK_OAK_LOG.defaultBlockState());
            level.setBlockAndUpdate(base.offset(1, y, -1), Blocks.DARK_OAK_LOG.defaultBlockState());
            level.setBlockAndUpdate(base.offset(-1, y, 1), Blocks.DARK_OAK_LOG.defaultBlockState());
            level.setBlockAndUpdate(base.offset(1, y, 1), Blocks.DARK_OAK_LOG.defaultBlockState());
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(base.offset(dx, 5, dz), Blocks.DARK_OAK_PLANKS.defaultBlockState());
                if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
                    level.setBlockAndUpdate(base.offset(dx, 6, dz), Blocks.DARK_OAK_FENCE.defaultBlockState());
                }
                level.setBlockAndUpdate(base.offset(dx, 8, dz), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(base.offset(0, 7, 0), Blocks.SOUL_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(base.offset(0, 6, -1), Blocks.BELL.defaultBlockState());
    }

    private static void placeLanternPost(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState());
        level.setBlockAndUpdate(pos.above(1), Blocks.DARK_OAK_FENCE.defaultBlockState());
        level.setBlockAndUpdate(pos.above(2), Blocks.DARK_OAK_FENCE.defaultBlockState());
        level.setBlockAndUpdate(pos.above(3), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    private static void buildPalisade(ServerLevel level, BlockPos center, int radius, boolean reinforced) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist < radius - 1.2 || dist > radius + 0.2) continue;
                // Leave 4 cardinal gateways open
                if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) continue;

                int wallH = reinforced ? 4 : 3;
                for (int y = 0; y < wallH; y++) {
                    BlockState wall = (y == 0 || reinforced)
                            ? Blocks.COBBLED_DEEPSLATE.defaultBlockState()
                            : Blocks.DARK_OAK_LOG.defaultBlockState();
                    level.setBlockAndUpdate(center.offset(dx, y, dz), wall);
                }
                if ((dx + dz) % 3 == 0) {
                    level.setBlockAndUpdate(center.offset(dx, wallH, dz), Blocks.DARK_OAK_FENCE.defaultBlockState());
                }
            }
        }
    }

    private static void populateVaultBonusAndStolenLoot(ServerLevel level, PaleRivalState state, BlockPos vaultPos, int tier) {
        BlockEntity be = level.getBlockEntity(vaultPos);
        if (!(be instanceof Container chest)) return;

        // Bonus enclave rewards scaled by tier
        chest.setItem(0, new ItemStack(Items.ENDER_PEARL, 2 + tier * 2));
        chest.setItem(1, new ItemStack(Items.IRON_INGOT, 6 + tier * 4));
        chest.setItem(2, new ItemStack(Items.AMETHYST_SHARD, 4 + tier * 3));
        if (tier >= 2) {
            chest.setItem(3, new ItemStack(Items.DIAMOND, tier));
            chest.setItem(4, new ItemStack(Items.GOLDEN_APPLE, tier));
        }
        if (tier >= 3) {
            chest.setItem(5, new ItemStack(Items.NETHERITE_SCRAP, 2));
        }
        chest.setChanged();

        syncVaultContents(level, state);
    }

    /**
     * Pushes any stolen player items stored in PaleRivalState directly into the
     * Enclave's Vault Sanctum chest so raiding the village returns 100% of stolen loot.
     */
    public static void syncVaultContents(ServerLevel level, PaleRivalState state) {
        BlockPos vaultPos = state.getVaultChestPos();
        if (vaultPos == null || !level.isLoaded(vaultPos)) return;
        BlockEntity be = level.getBlockEntity(vaultPos);
        if (!(be instanceof Container chest)) return;

        List<ItemStack> pending = state.drainStolenVault();
        for (ItemStack item : pending) {
            boolean placed = false;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                ItemStack existing = chest.getItem(slot);
                if (existing.isEmpty()) {
                    chest.setItem(slot, item.copy());
                    placed = true;
                    break;
                } else if (ItemStack.isSameItemSameComponents(existing, item) && existing.getCount() < existing.getMaxStackSize()) {
                    int space = existing.getMaxStackSize() - existing.getCount();
                    int move = Math.min(space, item.getCount());
                    existing.grow(move);
                    item.shrink(move);
                    if (item.isEmpty()) {
                        placed = true;
                        break;
                    }
                }
            }
            if (!placed && !item.isEmpty()) {
                // Keep overflow safely in persistent NBT until space opens
                state.addStolenItem(item);
            }
        }
        chest.setChanged();
    }

    private static void populateEnclaveInhabitants(ServerLevel level, PaleRivalState state, BlockPos center, int radius, int tier) {
        // 1. Spawn Shadow Scouts on the watchtowers
        spawnScout(level, center.offset(-radius + 3, 6, 0));
        if (tier >= 2) {
            spawnScout(level, center.offset(radius - 3, 6, 0));
        }

        // 2. Spawn Enclave Wardens patrolling streets
        int wardenCount = tier == 1 ? 2 : (tier == 2 ? 3 : 4);
        for (int i = 0; i < wardenCount; i++) {
            double ang = (i / (double) wardenCount) * Math.PI * 2.0;
            int wx = center.getX() + (int) Math.round(Math.cos(ang) * 6.5);
            int wz = center.getZ() + (int) Math.round(Math.sin(ang) * 6.5);
            EnclaveWardenEntity warden = ModEntities.ENCLAVE_WARDEN.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if (warden != null) {
                warden.moveTo(wx + 0.5, center.getY(), wz + 0.5, level.random.nextFloat() * 360f, 0f);
                level.addFreshEntity(warden);
            }
        }

        // 3. Spawn Night Pilferer residents inside the village
        for (int i = 0; i < tier; i++) {
            NightPilfererEntity pilferer = ModEntities.NIGHT_PILFERER.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if (pilferer != null) {
                pilferer.setEnclaveResident(true);
                pilferer.moveTo(center.getX() - 4.5 + i * 8.0, center.getY(), center.getZ() + 4.5, 0f, 0f);
                level.addFreshEntity(pilferer);
            }
        }

        // 4. Spawn the Pale Rival guarding their Enclave Sanctum
        PaleRivalEntity rival = ModEntities.PALE_RIVAL.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        if (rival != null) {
            rival.configureFromState(state, PaleRivalEntity.MODE_GUARDING_ENCLAVE);
            rival.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 3.5, 0f, 0f);
            level.addFreshEntity(rival);
            state.setActiveRivalUuid(rival.getUUID());
        }
    }

    private static void spawnScout(ServerLevel level, BlockPos pos) {
        ShadowScoutEntity scout = ModEntities.SHADOW_SCOUT.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        if (scout != null) {
            scout.setEnclaveWatch(true);
            scout.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(scout);
        }
    }

    private static BlockPos pickSafeEnclaveSite(ServerLevel level, BlockPos origin, RandomSource random) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 460.0 + random.nextDouble() * 320.0;
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos candidate = new BlockPos(x, y, z);
            if (y > 58 && !level.getBlockState(candidate.below()).liquid()) {
                return candidate;
            }
        }
        return origin.offset(520, 0, 260);
    }
}
