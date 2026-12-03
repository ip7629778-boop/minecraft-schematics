package com.ip762.paleshadow.command;

import com.ip762.paleshadow.director.RivalDirector;
import com.ip762.paleshadow.registry.ModBlocks;
import com.ip762.paleshadow.registry.ModItems;
import com.ip762.paleshadow.state.PaleRivalState;
import com.ip762.paleshadow.world.EnclaveBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.List;

/**
 * Operator / playtest commands for inspecting and testing Pale Shadow systems immediately.
 */
public final class PaleShadowCommands {
    private PaleShadowCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("paleshadow")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("status").executes(ctx -> showStatus(ctx.getSource())))
                .then(Commands.literal("stalk").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    PaleRivalState state = PaleRivalState.get(level);
                    boolean ok = RivalDirector.triggerStalkingEncounter(level, state, player);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            ok ? "Spawned a crouching Pale Shadow stalker ~18 blocks away." : "Could not find a loaded lurking spot nearby."
                    ), false);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("scare").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    PaleRivalState state = PaleRivalState.get(level);
                    boolean ok = RivalDirector.triggerScarePunch(level, state, player);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            ok ? "Spawned a 1-2 punch scare stalker!" : "Could not find a spot nearby."
                    ), false);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("heist").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    PaleRivalState state = PaleRivalState.get(level);
                    boolean ok = RivalDirector.triggerHeist(level, state, player.blockPosition());
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            ok ? "Dispatched a Pale Shadow stealth raid." : "No non-empty chest, decoy, or remembered base chest found."
                    ), false);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("ambush").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    PaleRivalState state = PaleRivalState.get(level);
                    boolean ok = RivalDirector.triggerAmbush(level, state, player, false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            ok ? "Triggered a Pale Rival PvP ambush (" + state.getTierMaterialName() + " Tier)!" : "Could not find an ambush spawn nearby."
                    ), false);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("challenge").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    PaleRivalState state = PaleRivalState.get(level);
                    boolean ok = RivalDirector.triggerAmbush(level, state, player, true);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            ok ? "Triggered a hit-and-run Pale Rival challenge skirmish!" : "Could not find a spawn nearby."
                    ), false);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("enclave")
                        .executes(ctx -> buildEnclaveCommand(ctx.getSource(), 0))
                        .then(Commands.argument("tier", IntegerArgumentType.integer(1, 4))
                                .executes(ctx -> buildEnclaveCommand(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier")))))
                .then(Commands.literal("testhouse").executes(ctx -> buildTestHouse(ctx.getSource())))
                .then(Commands.literal("banish").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    PaleRivalState.get(level).banishPermanently();
                    ctx.getSource().sendSuccess(() -> Component.literal("Pale Shadow permanently banished in this world."), true);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    PaleRivalState state = PaleRivalState.get(level);
                    state.resetWorldRival(level.getDayTime(), level.random);
                    ctx.getSource().sendSuccess(() -> Component.literal("Reset Pale Shadow — Tier 1 (Wood) Cycle Day 0: " + state.getRivalName()), true);
                    return 1;
                }))
        );
    }

    private static int buildTestHouse(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition().offset(2, 0, -4);

        // 9x6x9 cozy starter house right beside the player
        for (int dx = 0; dx < 9; dx++) {
            for (int dz = 0; dz < 9; dz++) {
                boolean edge = dx == 0 || dx == 8 || dz == 0 || dz == 8;
                boolean corner = (dx == 0 || dx == 8) && (dz == 0 || dz == 8);
                level.setBlockAndUpdate(origin.offset(dx, -1, dz), edge ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
                for (int y = 0; y < 4; y++) {
                    BlockPos p = origin.offset(dx, y, dz);
                    if (corner) {
                        level.setBlockAndUpdate(p, Blocks.SPRUCE_LOG.defaultBlockState());
                    } else if (edge) {
                        if (dz == 8 && dx == 4 && y < 2) {
                            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                        } else if (y == 1 && ((dx == 0 || dx == 8) && dz >= 3 && dz <= 5 || dz == 0 && dx >= 3 && dx <= 5)) {
                            level.setBlockAndUpdate(p, Blocks.GLASS_PANE.defaultBlockState());
                        } else {
                            level.setBlockAndUpdate(p, y == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
                        }
                    } else {
                        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                    }
                }
                level.setBlockAndUpdate(origin.offset(dx, 4, dz), edge ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }

        // Front oak door
        BlockPos doorBottom = origin.offset(4, 0, 8);
        level.setBlockAndUpdate(doorBottom, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        level.setBlockAndUpdate(doorBottom.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        // Furnishings: Crafting Table, Furnace, Bed, Torches, and Maxed-Out Gear Chest
        level.setBlockAndUpdate(origin.offset(2, 0, 1), Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(6, 0, 1), Blocks.FURNACE.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(1, 0, 2), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        level.setBlockAndUpdate(origin.offset(1, 0, 1), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        level.setBlockAndUpdate(origin.offset(4, 2, 4), Blocks.LANTERN.defaultBlockState());

        BlockPos chestPos = origin.offset(4, 0, 1);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        BlockEntity be = level.getBlockEntity(chestPos);
        if (be instanceof Container chest) {
            HolderLookup.RegistryLookup<Enchantment> enchReg = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

            ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
            ench(enchReg, sword, Enchantments.SHARPNESS, 5);
            ench(enchReg, sword, Enchantments.UNBREAKING, 3);
            ench(enchReg, sword, Enchantments.MENDING, 1);
            ench(enchReg, sword, Enchantments.LOOTING, 3);
            ench(enchReg, sword, Enchantments.SWEEPING_EDGE, 3);
            ench(enchReg, sword, Enchantments.FIRE_ASPECT, 2);

            ItemStack helm = new ItemStack(Items.NETHERITE_HELMET);
            ench(enchReg, helm, Enchantments.PROTECTION, 4);
            ench(enchReg, helm, Enchantments.UNBREAKING, 3);
            ench(enchReg, helm, Enchantments.MENDING, 1);
            ench(enchReg, helm, Enchantments.RESPIRATION, 3);
            ench(enchReg, helm, Enchantments.AQUA_AFFINITY, 1);

            ItemStack plate = new ItemStack(Items.NETHERITE_CHESTPLATE);
            ench(enchReg, plate, Enchantments.PROTECTION, 4);
            ench(enchReg, plate, Enchantments.UNBREAKING, 3);
            ench(enchReg, plate, Enchantments.MENDING, 1);

            ItemStack legs = new ItemStack(Items.NETHERITE_LEGGINGS);
            ench(enchReg, legs, Enchantments.PROTECTION, 4);
            ench(enchReg, legs, Enchantments.UNBREAKING, 3);
            ench(enchReg, legs, Enchantments.MENDING, 1);
            ench(enchReg, legs, Enchantments.SWIFT_SNEAK, 3);

            ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
            ench(enchReg, boots, Enchantments.PROTECTION, 4);
            ench(enchReg, boots, Enchantments.UNBREAKING, 3);
            ench(enchReg, boots, Enchantments.MENDING, 1);
            ench(enchReg, boots, Enchantments.FEATHER_FALLING, 4);
            ench(enchReg, boots, Enchantments.DEPTH_STRIDER, 3);

            ItemStack shield = new ItemStack(Items.SHIELD);
            ench(enchReg, shield, Enchantments.UNBREAKING, 3);
            ench(enchReg, shield, Enchantments.MENDING, 1);

            chest.setItem(0, sword);
            chest.setItem(1, helm);
            chest.setItem(2, plate);
            chest.setItem(3, legs);
            chest.setItem(4, boots);
            chest.setItem(5, shield);
            chest.setItem(6, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 64));
            chest.setItem(7, new ItemStack(Items.COBBLESTONE, 64));
            chest.setItem(8, new ItemStack(Items.COBBLESTONE, 64));
            chest.setItem(9, new ItemStack(Items.DIAMOND, 16));
            chest.setItem(10, new ItemStack(Items.IRON_INGOT, 32));
            chest.setItem(11, new ItemStack(ModBlocks.DECOY_CHEST.get(), 1));
            chest.setItem(12, new ItemStack(ModItems.WARD_LOCK.get(), 2));
            chest.setItem(13, new ItemStack(ModItems.ENDER_SNARE.get(), 2));
            chest.setChanged();
        }

        PaleRivalState state = PaleRivalState.get(level);
        state.setBasePos(origin.offset(4, 0, 4));
        state.rememberBaseChest(chestPos);

        source.sendSuccess(() -> Component.literal(
                "Built Pale Shadow Test House at " + origin.toShortString()
                        + " with maxed Netherite gear, 64 Enchanted Golden Apples, 128 Cobblestone, and counterplay tools!"
        ).withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    private static void ench(HolderLookup.RegistryLookup<Enchantment> reg, ItemStack stack, ResourceKey<Enchantment> key, int lvl) {
        Holder.Reference<Enchantment> holder = reg.getOrThrow(key);
        stack.enchant(holder, lvl);
    }

    private static int buildEnclaveCommand(CommandSourceStack source, int requestedTier) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        PaleRivalState state = PaleRivalState.get(level);
        int tier = requestedTier > 0 ? requestedTier : Math.max(1, state.getTier());
        BlockPos site = player.blockPosition().offset(72, 0, 0);
        BlockPos built = EnclaveBuilder.buildEnclaveAt(level, state, site, tier);
        source.sendSuccess(() -> Component.literal(
                "Generated Tier " + tier + " Hollow Enclave compound (5 Pale Shadows + 3 Vault Guards + trapped Vault + farms) at "
                        + built.toShortString()
        ).withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    private static int showStatus(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        PaleRivalState state = PaleRivalState.get(level);
        List<String> adaptations = state.getCombatMemory().getActiveAdaptationNames();
        String adaptText = adaptations.isEmpty() ? "None learned yet" : String.join(", ", adaptations);
        String enclaveText = state.getEnclavePos() != null
                ? state.getEnclavePos().toShortString() + " (Tier " + state.getBuiltEnclaveTier() + ")"
                : "Not built yet (spawns on Cycle Day 4)";
        double dayNum = 1.0 + (Math.max(0L, level.getDayTime() - state.getCycleStartDayTime()) / (double) PaleRivalState.TICKS_PER_DAY);
        String chapter = dayNum < 2.0 ? "Day 1: Silent Stalking"
                : dayNum < 5.0 ? "Days 2-4: Scare-Punches & Creeping"
                : dayNum < 6.5 ? "Days 5-6.5: Challenging"
                : "Day 7+: Stealing Until Invasion";
        String reinforceText = state.isInReinforceWindow(level.getGameTime())
                ? "ACTIVE (" + ((state.getReinforceUntilTick() - level.getGameTime()) / 20) + "s left — scare-punches active)"
                : "Inactive";

        source.sendSuccess(() -> Component.literal(
                "=== Pale Shadow Status ===\n"
                        + "Rival: " + state.getRivalName() + " (Gen " + state.getGeneration()
                        + ", Tier " + state.getTier() + " — " + state.getTierMaterialName() + ")\n"
                        + "Cycle Day: " + String.format("%.1f", dayNum) + " (" + chapter + ")\n"
                        + "Reinforce Window: " + reinforceText + "\n"
                        + "Heists: " + state.getSuccessfulHeists() + " | Defeats: " + state.getDefeats() + "\n"
                        + "Remembered base chests: " + state.getKnownBaseChests().size()
                        + " | Stolen stacks queued: " + state.getStolenVault().size() + "\n"
                        + "Hollow Enclave: " + enclaveText + "\n"
                        + "Active Adaptations: " + adaptText
        ).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }
}
