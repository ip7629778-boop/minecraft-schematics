package com.ip762.paleshadow.director;

import com.ip762.paleshadow.entity.NightPilfererEntity;
import com.ip762.paleshadow.entity.PaleRivalEntity;
import com.ip762.paleshadow.entity.ShadowScoutEntity;
import com.ip762.paleshadow.registry.ModEntities;
import com.ip762.paleshadow.state.PaleRivalState;
import com.ip762.paleshadow.state.RivalPhase;
import com.ip762.paleshadow.world.EnclaveBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * World-level Director ticking once per second on the Overworld.
 * Coordinates grace period, base discovery, dusk stalking horror, fair chest heists,
 * wild PvP ambushes, enclave vault syncing, and Nemesis respawns.
 */
public final class RivalDirector {
    private static final long GRACE_DAY_TICKS = 72000L;     // Day 3 (or earlier if Iron/Diamond/Bed)
    private static final long HEIST_COOLDOWN_TICKS = 36000L; // 1.5 in-game days between heists
    private static int tickAccumulator = 0;

    private RivalDirector() {
    }

    public static void onOverworldTick(ServerLevel level) {
        tickAccumulator++;
        if (tickAccumulator < 20) return;
        tickAccumulator = 0;

        if (level.players().isEmpty()) return;

        PaleRivalState state = PaleRivalState.get(level);
        if (state.getPhase() == RivalPhase.BANISHED) return;

        long gameTime = level.getGameTime();
        ServerPlayer primary = level.players().getFirst();

        // Always sync stolen loot into the Hollow Enclave Vault if player is near the enclave
        if (state.getEnclavePos() != null && !state.getStolenVault().isEmpty()) {
            EnclaveBuilder.syncVaultContents(level, state);
        }

        // Auto-discover player's base anchor from spawn/respawn bed or nearby chest cluster
        if (state.getBasePos() == null || gameTime % 2400L == 0) {
            BlockPos respawn = primary.getRespawnPosition();
            if (respawn != null) {
                state.setBasePos(respawn);
            } else if (state.getBasePos() == null) {
                BlockPos chest = HeistHelper.findNearbyLootTarget(level, primary.blockPosition(), 16);
                if (chest != null) {
                    state.setBasePos(chest);
                }
            }
        }

        // Handle post-defeat recovery & stronger adapted respawn
        if (state.getPhase() == RivalPhase.RECOVERING) {
            if (gameTime >= state.getRespawnTick()) {
                state.riseNextGeneration(level.random);
                primary.sendSystemMessage(
                        Component.literal("[Pale Shadow] A cold wind crosses the hills... " + state.getRivalName()
                                + " (Tier " + state.getTier() + ") has risen and claimed a new Hollow Enclave.")
                                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
                );
            }
            return;
        }

        // Check grace period exit (Day 3 OR player crafted/holds iron/diamond gear)
        if (state.getPhase() == RivalPhase.DORMANT) {
            boolean passedGrace = level.getDayTime() >= GRACE_DAY_TICKS || hasStarterProgression(primary);
            if (passedGrace) {
                state.setPhase(RivalPhase.SCOUTING);
                state.setNextEventTick(gameTime + 2400L);
            }
            return;
        }

        if (gameTime < state.getNextEventTick()) return;

        // Avoid overlapping active rival entities near the player
        if (!level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(96.0)).isEmpty()) {
            state.setNextEventTick(gameTime + 1200L);
            return;
        }

        long timeOfDay = level.getDayTime() % 24000L;
        boolean duskOrNight = timeOfDay >= 11500L && timeOfDay <= 23500L;

        // Priority 1: Fair Base Heist if cooldown elapsed and player is away from base OR distracted at night
        BlockPos base = state.getBasePos();
        if (base != null && (gameTime - state.getLastHeistTick()) >= HEIST_COOLDOWN_TICKS) {
            double distFromBase = Math.sqrt(primary.blockPosition().distSqr(base));
            if ((distFromBase > 48.0 && distFromBase < 160.0) || (duskOrNight && distFromBase > 24.0)) {
                if (triggerHeist(level, state, base)) {
                    state.setPhase(RivalPhase.HEISTING);
                    state.setNextEventTick(gameTime + 6000L);
                    return;
                }
            }
        }

        // Priority 2: Dusk/Night Stalking Horror or Wild Ambush
        if (duskOrNight) {
            boolean shouldAmbush = state.getSuccessfulHeists() > 0 && level.random.nextInt(3) == 0;
            if (shouldAmbush) {
                triggerAmbush(level, state, primary);
                state.setPhase(RivalPhase.HUNTING);
                state.setNextEventTick(gameTime + 9600L);
            } else {
                triggerStalkingEncounter(level, state, primary);
                state.setPhase(RivalPhase.SCOUTING);
                state.setNextEventTick(gameTime + 4800L);
            }
        } else {
            state.setNextEventTick(gameTime + 1200L);
        }
    }

    public static boolean triggerStalkingEncounter(ServerLevel level, PaleRivalState state, ServerPlayer player) {
        BlockPos spawnPos = findVantageSpot(level, player.blockPosition(), 42, 66);
        if (spawnPos == null) return false;

        if (level.random.nextInt(3) == 0) {
            ShadowScoutEntity scout = ModEntities.SHADOW_SCOUT.create(level, EntitySpawnReason.EVENT);
            if (scout == null) return false;
            scout.setEnclaveWatch(false);
            scout.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(scout);
        } else {
            PaleRivalEntity rival = ModEntities.PALE_RIVAL.create(level, EntitySpawnReason.EVENT);
            if (rival == null) return false;
            rival.configureFromState(state, PaleRivalEntity.MODE_STALKING);
            rival.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(rival);
            state.setActiveRivalUuid(rival.getUUID());
        }

        level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.55f, 0.7f);
        player.displayClientMessage(
                Component.literal("You feel pale eyes watching from the treeline...").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                true
        );
        return true;
    }

    public static boolean triggerHeist(ServerLevel level, PaleRivalState state, BlockPos searchCenter) {
        BlockPos targetChest = HeistHelper.findNearbyLootTarget(level, searchCenter, 22);
        if (targetChest == null) return false;

        BlockPos spawnPos = findVantageSpot(level, targetChest, 14, 24);
        if (spawnPos == null) spawnPos = targetChest.offset(10, 0, 10);

        if (state.getTier() >= 2 && level.random.nextBoolean()) {
            NightPilfererEntity pilferer = ModEntities.NIGHT_PILFERER.create(level, EntitySpawnReason.EVENT);
            if (pilferer == null) return false;
            pilferer.setHeistTarget(targetChest);
            pilferer.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(pilferer);
        } else {
            PaleRivalEntity rival = ModEntities.PALE_RIVAL.create(level, EntitySpawnReason.EVENT);
            if (rival == null) return false;
            rival.configureFromState(state, PaleRivalEntity.MODE_HEISTING);
            rival.setHeistTargetPos(targetChest);
            rival.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(rival);
            state.setActiveRivalUuid(rival.getUUID());
        }
        return true;
    }

    public static boolean triggerAmbush(ServerLevel level, PaleRivalState state, ServerPlayer player) {
        BlockPos spawnPos = findVantageSpot(level, player.blockPosition(), 16, 26);
        if (spawnPos == null) return false;

        PaleRivalEntity rival = ModEntities.PALE_RIVAL.create(level, EntitySpawnReason.EVENT);
        if (rival == null) return false;
        rival.configureFromState(state, PaleRivalEntity.MODE_COMBAT);
        rival.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
        rival.setTarget(player);
        level.addFreshEntity(rival);
        state.setActiveRivalUuid(rival.getUUID());

        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 0.9f, 0.65f);
        player.sendSystemMessage(
                Component.literal("[Pale Shadow] " + state.getRivalName() + " steps out of the dark to hunt you!")
                        .withStyle(ChatFormatting.GOLD)
        );
        return true;
    }

    private static BlockPos findVantageSpot(ServerLevel level, BlockPos center, int minDist, int maxDist) {
        for (int i = 0; i < 18; i++) {
            double ang = level.random.nextDouble() * Math.PI * 2.0;
            double dist = minDist + level.random.nextDouble() * (maxDist - minDist);
            int x = center.getX() + (int) Math.round(Math.cos(ang) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(ang) * dist);
            if (!level.isLoaded(new BlockPos(x, center.getY(), z))) continue;

            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (y > level.getMinY() + 4 && !level.getBlockState(pos.below()).liquid()) {
                return pos;
            }
        }
        return null;
    }

    private static boolean hasStarterProgression(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.IRON_INGOT) || stack.is(Items.IRON_PICKAXE) || stack.is(Items.IRON_SWORD)
                    || stack.is(Items.DIAMOND) || stack.is(Items.DIAMOND_SWORD)) {
                return true;
            }
        }
        return player.getRespawnPosition() != null;
    }
}
