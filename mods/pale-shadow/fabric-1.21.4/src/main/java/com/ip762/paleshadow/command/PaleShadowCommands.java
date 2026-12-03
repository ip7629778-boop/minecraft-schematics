package com.ip762.paleshadow.command;

import com.ip762.paleshadow.director.RivalDirector;
import com.ip762.paleshadow.state.PaleRivalState;
import com.ip762.paleshadow.world.EnclaveBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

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
