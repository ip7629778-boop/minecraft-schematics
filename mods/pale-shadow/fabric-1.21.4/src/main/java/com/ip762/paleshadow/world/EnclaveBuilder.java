package com.ip762.paleshadow.world;

import com.ip762.paleshadow.entity.EnclaveWardenEntity;
import com.ip762.paleshadow.entity.NightPilfererEntity;
import com.ip762.paleshadow.entity.PaleRivalEntity;
import com.ip762.paleshadow.entity.ShadowScoutEntity;
import com.ip762.paleshadow.registry.ModEntities;
import com.ip762.paleshadow.registry.ModItems;
import com.ip762.paleshadow.state.PaleRivalState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Generates the Hollow Enclave — a large, sprawling dark village (double-size settlement)
 * defended by ~5 Pale Shadows (1 Rival Leader + 4 Pale Shadow Lieutenants), Shadow Scouts,
 * Enclave Wardens, and Night Pilferers, featuring a Desert-Temple-style sunken multi-trap
 * Vault Sanctum packed with valuable treasure and 100% of stolen player loot.
 */
public final class EnclaveBuilder {
    private EnclaveBuilder() {
    }

    public static BlockPos ensureEnclaveExists(ServerLevel level, PaleRivalState state, BlockPos playerOrigin) {
        int desiredTier = Math.max(1, Math.min(4, state.getTier()));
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

    /**
     * When a player permanently moves very far away (>1500 blocks), drains any remaining
     * items from the old Vault Sanctum chest back into PaleRivalState (zero lost or duplicated loot)
     * and builds a fresh Hollow Enclave 460-780 blocks from the player's new home.
     */
    public static BlockPos relocateEnclaveNear(ServerLevel level, PaleRivalState state, BlockPos newBasePos) {
        BlockPos oldVault = state.getVaultChestPos();
        if (oldVault != null) {
            level.getChunkAt(oldVault);
            BlockEntity be = level.getBlockEntity(oldVault);
            if (be instanceof Container chest) {
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    ItemStack stack = chest.getItem(i);
                    if (!stack.isEmpty()) {
                        state.addStolenItem(stack.copy());
                        chest.setItem(i, ItemStack.EMPTY);
                    }
                }
                chest.setChanged();
            }
        }
        state.clearEnclaveForRelocation();
        int desiredTier = Math.max(1, Math.min(4, state.getTier()));
        BlockPos newSite = pickSafeEnclaveSite(level, newBasePos, level.random);
        return buildEnclaveAt(level, state, newSite, desiredTier);
    }

    public static BlockPos buildEnclaveAt(ServerLevel level, PaleRivalState state, BlockPos rawCenter, int tier) {
        int clampedTier = Math.max(1, Math.min(4, tier));
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rawCenter.getX(), rawCenter.getZ());
        if (groundY < level.getMinY() + 14) groundY = 70;
        BlockPos center = new BlockPos(rawCenter.getX(), groundY, rawCenter.getZ());

        // Double-size sprawling dark village radius: 20 (T1), 25 (T2), 30 (T3/T4)
        int radius = clampedTier == 1 ? 20 : (clampedTier == 2 ? 25 : 30);

        // 1. Level village terrain, cobbled deepslate avenues, and coarse-dirt yards
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > radius + 0.5) continue;

                BlockPos floor = center.offset(dx, -1, dz);
                for (int down = 1; down <= 6; down++) {
                    BlockPos below = floor.below(down);
                    if (level.getBlockState(below).isAir() || level.getBlockState(below).liquid()) {
                        level.setBlockAndUpdate(below, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                    }
                }
                for (int up = 0; up <= 12; up++) {
                    level.setBlockAndUpdate(center.offset(dx, up, dz), Blocks.AIR.defaultBlockState());
                }

                boolean isRoad = Math.abs(dx) <= 2 || Math.abs(dz) <= 2 || Math.abs(dist - (radius - 6)) < 1.3;
                BlockState ground = isRoad
                        ? (level.random.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState())
                        : (level.random.nextInt(3) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                level.setBlockAndUpdate(floor, ground);
            }
        }

        // 2. Central Obsidian Vault Sanctum + Desert-Temple-Style Sunken Multi-Trap Treasure Vault!
        BlockPos stolenVaultChestPos = buildTrappedVaultSanctum(level, center, clampedTier);

        // 3. Sprawling Dark Village Houses (6 to 8 distinct dark cottages + loot barrels)
        buildDarkCottage(level, center.offset(-14, 0, -13), clampedTier, true);
        buildDarkCottage(level, center.offset(9, 0, -13), clampedTier, false);
        buildDarkCottage(level, center.offset(-14, 0, 8), clampedTier, false);
        buildDarkCottage(level, center.offset(9, 0, 8), clampedTier, true);
        buildDarkCottage(level, center.offset(-16, 0, -3), clampedTier, false);
        buildDarkCottage(level, center.offset(11, 0, -3), clampedTier, true);
        if (clampedTier >= 2) {
            buildDarkCottage(level, center.offset(-3, 0, -17), clampedTier, true);
            buildDarkCottage(level, center.offset(-3, 0, 13), clampedTier, false);
        }

        // 4. Four Corner Soul-Lantern Watchtowers with Alarm Bells
        int towerOff = radius - 6;
        buildWatchtower(level, center.offset(-towerOff, 0, -towerOff));
        buildWatchtower(level, center.offset(towerOff, 0, -towerOff));
        buildWatchtower(level, center.offset(-towerOff, 0, towerOff));
        buildWatchtower(level, center.offset(towerOff, 0, towerOff));

        // 5. Soul-Lantern Street Lamps along the main crossroad avenues
        for (int p : new int[]{-7, 7, -14, 14}) {
            if (Math.abs(p) < radius - 3) {
                placeLanternPost(level, center.offset(p, 0, -3));
                placeLanternPost(level, center.offset(p, 0, 3));
                placeLanternPost(level, center.offset(-3, 0, p));
                placeLanternPost(level, center.offset(3, 0, p));
            }
        }

        // 6. Fortified Palisade Perimeter Wall with 4 Arched Gateways
        buildPalisade(level, center, radius, clampedTier >= 3);

        // 7. Outer Compound Farmlands, Hay Yards & Soul-Lantern Scarecrows around the walls!
        buildCompoundFarms(level, center, radius);

        state.setEnclavePos(center, stolenVaultChestPos, clampedTier);
        syncVaultContents(level, state);
        populateEnclaveInhabitants(level, state, center, radius, clampedTier);
        return center;
    }

    /**
     * Builds the central Vault Sanctum with:
     * - Trap 1: Entrance Corridor Tripwire + Concealed Arrow Dispensers
     * - Trap 2: Classic Desert-Temple Sunken Vault Shaft with a central Stone Pressure Plate over a 3x3 TNT charge
     * - 4 High-Value Vault Treasure Chests (North = 100% stolen player loot, E/W/S = rich enclave treasure!)
     */
    private static BlockPos buildTrappedVaultSanctum(ServerLevel level, BlockPos center, int tier) {
        int h = 6;
        // Surface Sanctum Hall (7x7) with arched south gateway
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                boolean doorway = dz == 3 && Math.abs(dx) <= 1;

                level.setBlockAndUpdate(center.offset(dx, -1, dz), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                for (int y = 0; y < h; y++) {
                    BlockPos p = center.offset(dx, y, dz);
                    if (corner) {
                        level.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
                    } else if (edge) {
                        if (doorway && y < 3) {
                            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                        } else if (y == 2 && (Math.abs(dx) == 3 || dz == -3)) {
                            level.setBlockAndUpdate(p, Blocks.IRON_BARS.defaultBlockState());
                        } else {
                            level.setBlockAndUpdate(p, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                        }
                    } else {
                        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                    }
                }
                level.setBlockAndUpdate(center.offset(dx, h, dz), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
            }
        }

        // Tall soul-campfire beacon on roof visible from far away
        level.setBlockAndUpdate(center.offset(0, h + 1, 0), Blocks.SOUL_CAMPFIRE.defaultBlockState());
        level.setBlockAndUpdate(center.offset(-2, 4, 2), Blocks.SOUL_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(center.offset(2, 4, 2), Blocks.SOUL_LANTERN.defaultBlockState());

        // TRAP 1: Concealed Tripwire + Arrow Dispensers flanking the sanctum doorway (scaled by tier!)
        int arrowCount = 12 + tier * 8;
        BlockPos westDispenserPos = center.offset(-2, 1, 2);
        BlockPos eastDispenserPos = center.offset(2, 1, 2);
        level.setBlockAndUpdate(westDispenserPos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(eastDispenserPos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.WEST));
        loadArrows(level, westDispenserPos, arrowCount);
        loadArrows(level, eastDispenserPos, arrowCount);

        // Higher tiers (Iron+) add a second elevated crossfire dispenser trap inside the Sanctum!
        if (tier >= 2) {
            BlockPos northDispenser = center.offset(0, 2, -2);
            level.setBlockAndUpdate(northDispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
            loadArrows(level, northDispenser, arrowCount);
        }
        if (tier >= 3) {
            // Sticky cobweb slow corners inside the sanctum for Diamond & Netherite tiers
            level.setBlockAndUpdate(center.offset(-2, 0, -2), Blocks.COBWEB.defaultBlockState());
            level.setBlockAndUpdate(center.offset(2, 0, -2), Blocks.COBWEB.defaultBlockState());
        }

        // Tripwire hooks right under the dispensers wired across the doorway
        level.setBlockAndUpdate(center.offset(-2, 0, 2), Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(center.offset(2, 0, 2), Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.WEST));
        level.setBlockAndUpdate(center.offset(-1, 0, 2), Blocks.TRIPWIRE.defaultBlockState());
        level.setBlockAndUpdate(center.offset(0, 0, 2), Blocks.TRIPWIRE.defaultBlockState());
        level.setBlockAndUpdate(center.offset(1, 0, 2), Blocks.TRIPWIRE.defaultBlockState());

        // Chiseled deepslate center trap-shaft cover (player digs down carefully like a Desert Temple!)
        level.setBlockAndUpdate(center.offset(0, -1, 0), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        level.setBlockAndUpdate(center.offset(0, 0, 0), Blocks.BLACK_CARPET.defaultBlockState());

        // TRAP 2: Sunken Desert-Temple-Style Treasure Chamber (y = -2 down to -7)
        int pitBottom = -7;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean outerWall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                for (int y = -2; y >= pitBottom - 2; y--) {
                    BlockPos p = center.offset(dx, y, dz);
                    if (outerWall || y == pitBottom - 2) {
                        level.setBlockAndUpdate(p, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    } else if (y == pitBottom - 1) {
                        // Hidden 3x3 TNT charge directly beneath the chamber floor!
                        if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                            level.setBlockAndUpdate(p, Blocks.TNT.defaultBlockState());
                        } else {
                            level.setBlockAndUpdate(p, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                        }
                    } else if (y == pitBottom) {
                        // Chamber floor (center is deepslate directly over TNT!)
                        level.setBlockAndUpdate(p, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    } else {
                        // Open shaft in middle (3x3 shaft from -2 to -4, widening to 5x5 vault room at -5..-6)
                        if (y >= -4 && (Math.abs(dx) == 2 || Math.abs(dz) == 2)) {
                            level.setBlockAndUpdate(p, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                        } else {
                            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        // The Iconic Desert-Temple Central Stone Pressure Plate directly above the TNT!
        level.setBlockAndUpdate(center.offset(0, pitBottom + 1, 0), Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
        // Dim soul torches in vault corners so the sunken treasure room looks dramatic and readable
        level.setBlockAndUpdate(center.offset(-2, pitBottom + 2, -2), Blocks.SOUL_TORCH.defaultBlockState());
        level.setBlockAndUpdate(center.offset(2, pitBottom + 2, -2), Blocks.SOUL_TORCH.defaultBlockState());
        level.setBlockAndUpdate(center.offset(-2, pitBottom + 2, 2), Blocks.SOUL_TORCH.defaultBlockState());
        level.setBlockAndUpdate(center.offset(2, pitBottom + 2, 2), Blocks.SOUL_TORCH.defaultBlockState());

        // 4 High-Value Vault Treasure Chests along the 4 inner walls of the sunken vault!
        BlockPos northChest = center.offset(0, pitBottom + 1, -2); // Stolen player loot vault
        BlockPos southChest = center.offset(0, pitBottom + 1, 2);
        BlockPos westChest = center.offset(-2, pitBottom + 1, 0);
        BlockPos eastChest = center.offset(2, pitBottom + 1, 0);

        level.setBlockAndUpdate(northChest, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(southChest, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(westChest, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(eastChest, Blocks.CHEST.defaultBlockState());

        fillHighValueVaultChests(level, northChest, southChest, westChest, eastChest, tier);
        return northChest;
    }

    private static void loadArrows(ServerLevel level, BlockPos pos, int count) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof Container c) {
            c.setItem(0, new ItemStack(Items.ARROW, count));
            c.setChanged();
        }
    }

    private static void fillHighValueVaultChests(ServerLevel level, BlockPos north, BlockPos south, BlockPos west, BlockPos east, int tier) {
        // South Chest: Gems, Gold & Rare Metals
        fillChest(level, south, List.of(
                new ItemStack(Items.DIAMOND, 3 + tier * 2),
                new ItemStack(Items.GOLD_BLOCK, 1 + tier),
                new ItemStack(Items.EMERALD, 6 + tier * 4),
                new ItemStack(Items.IRON_BLOCK, 1 + tier),
                tier >= 2 ? new ItemStack(Items.NETHERITE_SCRAP, tier) : new ItemStack(Items.AMETHYST_SHARD, 8),
                tier >= 4 ? new ItemStack(Items.NETHERITE_INGOT, 1) : new ItemStack(Items.LAPIS_LAZULI, 12)
        ));

        // West Chest: Combat Relics & Counterplay Gear
        fillChest(level, west, List.of(
                new ItemStack(Items.GOLDEN_APPLE, 2 + tier),
                tier >= 3 ? new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1) : new ItemStack(Items.EXPERIENCE_BOTTLE, 10),
                new ItemStack(Items.ENDER_PEARL, 6 + tier * 2),
                new ItemStack(ModItems.WARD_LOCK, 2),
                new ItemStack(ModItems.ENDER_SNARE, 2),
                tier >= 2 ? new ItemStack(Items.TOTEM_OF_UNDYING, 1) : new ItemStack(Items.SHIELD, 1)
        ));

        // East Chest: Rare Exploration & End/Nether Spoils
        fillChest(level, east, List.of(
                new ItemStack(Items.BLAZE_ROD, 4 + tier * 2),
                new ItemStack(Items.ECHO_SHARD, 2 + tier),
                new ItemStack(Items.CRYING_OBSIDIAN, 6),
                new ItemStack(Items.DIAMOND_PICKAXE, 1),
                tier >= 3 ? new ItemStack(Items.DIAMOND_CHESTPLATE, 1) : new ItemStack(Items.IRON_CHESTPLATE, 1),
                new ItemStack(Items.SADDLE, 1)
        ));

        // North Chest starts with a baseline cache and holds 100% of stolen player loot synced in!
        fillChest(level, north, List.of(
                new ItemStack(Items.IRON_INGOT, 8 + tier * 4),
                new ItemStack(Items.DIAMOND, 2 + tier)
        ));
    }

    private static void fillChest(ServerLevel level, BlockPos pos, List<ItemStack> items) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof Container chest)) return;
        for (int i = 0; i < items.size() && i < chest.getContainerSize(); i++) {
            chest.setItem(i, items.get(i));
        }
        chest.setChanged();
    }

    private static void buildDarkCottage(ServerLevel level, BlockPos origin, int tier, boolean hasTrapBarrel) {
        for (int dx = 0; dx <= 5; dx++) {
            for (int dz = 0; dz <= 5; dz++) {
                boolean edge = dx == 0 || dx == 5 || dz == 0 || dz == 5;
                boolean corner = (dx == 0 || dx == 5) && (dz == 0 || dz == 5);
                boolean door = dz == 5 && dx == 2;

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
        BlockPos barrelPos = origin.offset(1, 0, 1);
        level.setBlockAndUpdate(barrelPos, Blocks.BARREL.defaultBlockState());
        fillChest(level, barrelPos, List.of(
                new ItemStack(Items.IRON_INGOT, 3 + tier * 2),
                new ItemStack(Items.GOLD_INGOT, 2 + tier),
                new ItemStack(Items.COOKED_BEEF, 6),
                new ItemStack(Items.ARROW, 12),
                hasTrapBarrel ? new ItemStack(Items.DIAMOND, 1 + (tier / 2)) : new ItemStack(Items.ENDER_PEARL, 2)
        ));
        level.setBlockAndUpdate(origin.offset(4, 0, 1), Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(2, 2, 2), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    /**
     * Descendable Watchtower with a real walkable exterior staircase from ground y=0
     * to the top deck (y=5) and an open parapet doorway so Bow Scouts are NEVER trapped
     * and rush straight down to fight when the player invades the compound!
     */
    private static void buildWatchtower(ServerLevel level, BlockPos base) {
        // 4 sturdy corner logs up to roof y=8
        for (int y = 0; y <= 8; y++) {
            level.setBlockAndUpdate(base.offset(-1, y, -1), Blocks.DARK_OAK_LOG.defaultBlockState());
            level.setBlockAndUpdate(base.offset(1, y, -1), Blocks.DARK_OAK_LOG.defaultBlockState());
            level.setBlockAndUpdate(base.offset(-1, y, 1), Blocks.DARK_OAK_LOG.defaultBlockState());
            level.setBlockAndUpdate(base.offset(1, y, 1), Blocks.DARK_OAK_LOG.defaultBlockState());
        }
        // Platform deck at y=5 with open staircase exit on South (dx=0, dz=1)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(base.offset(dx, 5, dz), Blocks.DARK_OAK_PLANKS.defaultBlockState());
                boolean isParapet = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                boolean isStairExit = (dx == 0 && dz == 1);
                if (isParapet && !isStairExit) {
                    level.setBlockAndUpdate(base.offset(dx, 6, dz), Blocks.DARK_OAK_FENCE.defaultBlockState());
                } else if (isStairExit) {
                    level.setBlockAndUpdate(base.offset(dx, 6, dz), Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(base.offset(dx, 7, dz), Blocks.AIR.defaultBlockState());
                }
                level.setBlockAndUpdate(base.offset(dx, 8, dz), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
            }
        }
        // Walkable exterior staircase descending South (dz = +2..+6, y = 4..0) — 100% pathfindable by mobs!
        for (int step = 0; step < 5; step++) {
            int y = 4 - step;
            int dz = 2 + step;
            // Solid support column underneath each step
            for (int fillY = -1; fillY < y; fillY++) {
                level.setBlockAndUpdate(base.offset(0, fillY, dz), Blocks.COBBLED_DEEPSLATE.defaultBlockState());
            }
            level.setBlockAndUpdate(base.offset(0, y, dz), Blocks.DARK_OAK_PLANKS.defaultBlockState());
            // Clear headroom above steps
            level.setBlockAndUpdate(base.offset(0, y + 1, dz), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(base.offset(0, y + 2, dz), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(base.offset(0, y + 3, dz), Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(base.offset(0, 7, 0), Blocks.SOUL_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(base.offset(0, 6, -1), Blocks.BELL.defaultBlockState());
    }

    /**
     * Builds irrigated dark-compound farms & hay supply yards around the outer palisade
     * so the Hollow Enclave feels like an active, lived-in rival settlement.
     */
    private static void buildCompoundFarms(ServerLevel level, BlockPos center, int radius) {
        int farmDist = radius + 4;
        buildSingleFarmPlot(level, center.offset(6, 0, -farmDist), Blocks.WHEAT.defaultBlockState());
        buildSingleFarmPlot(level, center.offset(-12, 0, farmDist - 5), Blocks.CARROTS.defaultBlockState());
        buildSingleFarmPlot(level, center.offset(farmDist - 2, 0, 5), Blocks.BEETROOTS.defaultBlockState());
        buildSingleFarmPlot(level, center.offset(-farmDist - 4, 0, -10), Blocks.WHEAT.defaultBlockState());
    }

    private static void buildSingleFarmPlot(ServerLevel level, BlockPos origin, BlockState cropState) {
        int baseY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX() + 3, origin.getZ() + 3);
        if (baseY < level.getMinY() + 6) return;
        BlockPos start = new BlockPos(origin.getX(), baseY, origin.getZ());

        for (int dx = 0; dx <= 6; dx++) {
            for (int dz = 0; dz <= 6; dz++) {
                boolean border = dx == 0 || dx == 6 || dz == 0 || dz == 6;
                boolean gate = (dz == 0 && dx == 3) || (dz == 6 && dx == 3);
                // Solid soil foundation
                for (int down = 1; down <= 4; down++) {
                    BlockPos below = start.offset(dx, -down, dz);
                    if (level.getBlockState(below).isAir() || level.getBlockState(below).liquid()) {
                        level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
                    }
                }
                for (int up = 0; up <= 4; up++) {
                    level.setBlockAndUpdate(start.offset(dx, up, dz), Blocks.AIR.defaultBlockState());
                }

                if (border) {
                    level.setBlockAndUpdate(start.offset(dx, -1, dz), Blocks.DARK_OAK_LOG.defaultBlockState());
                    if (!gate) {
                        level.setBlockAndUpdate(start.offset(dx, 0, dz), Blocks.DARK_OAK_FENCE.defaultBlockState());
                    }
                } else if (dx == 3) {
                    // Central irrigation channel
                    level.setBlockAndUpdate(start.offset(dx, -1, dz), Blocks.WATER.defaultBlockState());
                } else {
                    level.setBlockAndUpdate(start.offset(dx, -1, dz), Blocks.FARMLAND.defaultBlockState());
                    level.setBlockAndUpdate(start.offset(dx, 0, dz), cropState);
                }
            }
        }
        // Hay bales, composter & soul-lantern post at farm edge
        level.setBlockAndUpdate(start.offset(0, 1, 0), Blocks.SOUL_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(start.offset(6, 0, 1), Blocks.HAY_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(start.offset(6, 0, 2), Blocks.COMPOSTER.defaultBlockState());
        level.setBlockAndUpdate(start.offset(1, 0, 5), Blocks.CARVED_PUMPKIN.defaultBlockState());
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
                // 4 wide cardinal gateways
                if (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) continue;

                int wallH = reinforced ? 5 : 4;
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
                state.addStolenItem(item);
            }
        }
        chest.setChanged();
    }

    /**
     * Populates the large dark village with ~5 Pale Shadows (1 Named Leader + 4 Pale Shadow Lieutenants),
     * 4 Watchtower Shadow Scouts, Enclave Wardens, and Night Pilferers!
     */
    private static void populateEnclaveInhabitants(ServerLevel level, PaleRivalState state, BlockPos center, int radius, int tier) {
        int towerOff = radius - 6;
        int gen = state.getGeneration();

        // 1. 4 Bow Shadow Scouts on the corner watchtowers (deck is at y+6, stairs descend to ground on breach!)
        spawnScout(level, center.offset(-towerOff, 6, -towerOff), center, radius, gen);
        spawnScout(level, center.offset(towerOff, 6, -towerOff), center, radius, gen);
        spawnScout(level, center.offset(-towerOff, 6, towerOff), center, radius, gen);
        spawnScout(level, center.offset(towerOff, 6, towerOff), center, radius, gen);

        // 2. 5 Pale Shadows outside (1 Named Rival Leader at Sanctum + 4 Pale Shadow Lieutenants patrolling avenues)
        PaleRivalEntity leader = ModEntities.PALE_RIVAL.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        if (leader != null) {
            leader.configureFromState(state, PaleRivalEntity.MODE_GUARDING_ENCLAVE, false);
            leader.setEnclaveTerritory(center, radius, gen);
            leader.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 4.5, 0f, 0f);
            level.addFreshEntity(leader);
            state.setActiveRivalUuid(leader.getUUID());
        }

        int[][] shadowSpots = {{-9, -9}, {9, -9}, {-9, 9}, {9, 9}};
        for (int[] off : shadowSpots) {
            PaleRivalEntity shadow = ModEntities.PALE_RIVAL.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if (shadow != null) {
                shadow.configureFromState(state, PaleRivalEntity.MODE_GUARDING_ENCLAVE, true);
                shadow.setEnclaveTerritory(center, radius, gen);
                shadow.moveTo(center.getX() + off[0] + 0.5, center.getY(), center.getZ() + off[1] + 0.5, level.random.nextFloat() * 360f, 0f);
                level.addFreshEntity(shadow);
            }
        }

        // 3. Dedicated Inner Sanctum & Sunken Vault Chamber Guards (territory-locked, slightly weaker,
        //    NEVER leave their treasure room — prevents Ender-Pearl lure exploits!)
        spawnVaultGuard(level, state, center.offset(0, 0, -1), center, 5);   // Upper Sanctum Guard
        BlockPos vaultRoomCenter = center.offset(0, -6, 0);
        spawnVaultGuard(level, state, center.offset(-1, -6, -1), vaultRoomCenter, 4); // Sunken Vault Guard 1
        spawnVaultGuard(level, state, center.offset(1, -6, 1), vaultRoomCenter, 4);   // Sunken Vault Guard 2

        // 4. Enclave Wardens guarding the 4 gateways (strict compound boundary discipline)
        int gateDist = radius - 4;
        int[][] gateSpots = {{0, -gateDist}, {0, gateDist}, {-gateDist, 0}, {gateDist, 0}};
        for (int[] g : gateSpots) {
            EnclaveWardenEntity warden = ModEntities.ENCLAVE_WARDEN.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if (warden != null) {
                warden.setEnclaveTerritory(center, radius, gen);
                warden.moveTo(center.getX() + g[0] + 0.5, center.getY(), center.getZ() + g[1] + 0.5, level.random.nextFloat() * 360f, 0f);
                level.addFreshEntity(warden);
            }
        }

        // 5. Night Pilferer village residents
        for (int i = 0; i < 3; i++) {
            NightPilfererEntity pilferer = ModEntities.NIGHT_PILFERER.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if (pilferer != null) {
                pilferer.setEnclaveResident(true, gen);
                pilferer.moveTo(center.getX() - 10.0 + i * 10.0, center.getY(), center.getZ() + 12.0, 0f, 0f);
                level.addFreshEntity(pilferer);
            }
        }
    }

    private static void spawnVaultGuard(ServerLevel level, PaleRivalState state, BlockPos spawnPos, BlockPos roomAnchor, int roomRadius) {
        PaleRivalEntity guard = ModEntities.PALE_RIVAL.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        if (guard != null) {
            guard.configureAsVaultGuard(state, roomAnchor, roomRadius);
            guard.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, level.random.nextFloat() * 360f, 0f);
            level.addFreshEntity(guard);
        }
    }

    private static void spawnScout(ServerLevel level, BlockPos pos, BlockPos enclaveCenter, int enclaveRadius, int generationId) {
        ShadowScoutEntity scout = ModEntities.SHADOW_SCOUT.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        if (scout != null) {
            scout.setEnclaveWatch(true, enclaveCenter, enclaveRadius, generationId);
            scout.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(scout);
        }
    }

    private static BlockPos pickSafeEnclaveSite(ServerLevel level, BlockPos origin, RandomSource random) {
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 460.0 + random.nextDouble() * 340.0;
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos candidate = new BlockPos(x, y, z);
            if (y > 62 && !level.getBlockState(candidate.below()).liquid()) {
                return candidate;
            }
        }
        return origin.offset(520, 0, 260);
    }
}
