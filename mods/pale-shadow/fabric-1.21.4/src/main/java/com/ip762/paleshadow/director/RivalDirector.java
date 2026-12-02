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
 * Coordinates:
 * - Close-range (~15-23 block) sneaking horror stalking with random vanish/reappear
 * - Long-range base chest raids even when the player is far away exploring/hunting
 * - Live raids & dropped-item snatches with cocky challenge skirmishes
 * - 4-tier escalation (Wood -> Iron -> Diamond -> Netherite) and dark village vaults
 */
public final class RivalDirector {
    private static final long GRACE_DAY_TICKS = 72000L;      // Day 3 (or earlier if Iron/Diamond/Bed)
    private static final long HEIST_COOLDOWN_TICKS = 30000L; // ~1.25 in-game days between heists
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

        // Sync stolen loot into the Hollow Enclave Vault whenever loaded
        if (state.getEnclavePos() != null && !state.getStolenVault().isEmpty()) {
            EnclaveBuilder.syncVaultContents(level, state);
        }

        // Continuously discover & remember player's base anchor and chests so long-range raids work when exploring!
        if (gameTime % 600L == 0 || state.getBasePos() == null) {
            BlockPos respawn = primary.getRespawnPosition();
            if (respawn != null) {
                BlockPos prevBase = state.getBasePos();
                if (prevBase == null || prevBase.distSqr(respawn) > 250.0 * 250.0) {
                    state.pruneDistantBaseChests(respawn, 1200.0);
                }
                state.setBasePos(respawn);
            }
            HeistHelper.scanAndRememberBaseChests(level, state, primary.blockPosition(), 16);
            if (state.getBasePos() == null && !state.getKnownBaseChests().isEmpty()) {
                state.setBasePos(BlockPos.of(state.getKnownBaseChests().iterator().next()));
            }

            // If the player permanently moved very far (>1500 blocks) from the old Enclave,
            // pack up the Vault safely and relocate the Hollow Enclave near their new home!
            BlockPos activeBase = state.getBasePos();
            BlockPos oldEnclave = state.getEnclavePos();
            if (activeBase != null && oldEnclave != null
                    && activeBase.distSqr(oldEnclave) > 1500.0 * 1500.0
                    && primary.blockPosition().distSqr(oldEnclave) > 1200.0 * 1200.0) {
                EnclaveBuilder.relocateEnclaveNear(level, state, activeBase);
                primary.sendSystemMessage(
                        Component.literal("[Pale Shadow] You moved far away... yet pale smoke rises beyond your new horizon.")
                                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
                );
            }
        }

        // Handle post-defeat recovery & stronger adapted respawn (Wood -> Iron -> Diamond -> Netherite)
        if (state.getPhase() == RivalPhase.RECOVERING) {
            if (gameTime >= state.getRespawnTick()) {
                state.riseNextGeneration(level.random);
                primary.sendSystemMessage(
                        Component.literal("[Pale Shadow] A cold wind crosses the hills... " + state.getRivalName()
                                + " (Tier " + state.getTier() + " — " + state.getTierMaterialName()
                                + ") has risen and claimed a new Hollow Enclave.")
                                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
                );
            }
            return;
        }

        // Check grace period exit (Day 3 OR player crafted/holds iron/diamond gear or set a bed)
        if (state.getPhase() == RivalPhase.DORMANT) {
            boolean passedGrace = level.getDayTime() >= GRACE_DAY_TICKS || hasStarterProgression(primary);
            if (passedGrace) {
                state.setPhase(RivalPhase.SCOUTING);
                state.setNextEventTick(gameTime + 1800L);
            }
            return;
        }

        // Automatically generate the Hollow Enclave dark village once Day 3 arrives (don't wait for first heist!)
        if (state.getEnclavePos() == null && level.getDayTime() >= GRACE_DAY_TICKS) {
            BlockPos origin = state.getBasePos() != null ? state.getBasePos() : primary.blockPosition();
            EnclaveBuilder.ensureEnclaveExists(level, state, origin);
            primary.sendSystemMessage(
                    Component.literal("[Pale Shadow] Dark soul-smoke rises somewhere beyond the treeline... a Hollow Enclave has been built.")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
            );
        }

        if (gameTime < state.getNextEventTick()) return;

        if (!level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(72.0)).isEmpty()) {
            state.setNextEventTick(gameTime + 900L);
            return;
        }

        long timeOfDay = level.getDayTime() % 24000L;
        boolean duskOrNight = timeOfDay >= 11500L && timeOfDay <= 23500L;

        // Priority 1: Base Heist — works BOTH when player is FAR AWAY exploring (>90 blocks) AND nearby at night!
        BlockPos base = state.getBasePos();
        if ((base != null || !state.getKnownBaseChests().isEmpty())
                && (gameTime - state.getLastHeistTick()) >= HEIST_COOLDOWN_TICKS) {
            double distFromBase = base != null ? Math.sqrt(primary.blockPosition().distSqr(base)) : 999.0;

            if (distFromBase > 90.0) {
                // Player is far away hunting/exploring — execute true remote stealth heist on remembered base chests!
                if (HeistHelper.executeRemoteBaseRaid(level, state)) {
                    state.setPhase(RivalPhase.HEISTING);
                    state.setNextEventTick(gameTime + 4800L);
                    return;
                }
            } else if (duskOrNight || distFromBase > 24.0) {
                // Player is within region — spawn physical sneaking raider!
                BlockPos targetOrigin = base != null ? base : primary.blockPosition();
                if (triggerHeist(level, state, targetOrigin)) {
                    state.setPhase(RivalPhase.HEISTING);
                    state.setNextEventTick(gameTime + 4800L);
                    return;
                }
            }
        }

        // Priority 2: Close-Range Sneaking Horror Stalking, Challenge Skirmish, or Full Ambush
        if (duskOrNight || level.random.nextInt(4) == 0) {
            int roll = level.random.nextInt(10);
            if (state.getSuccessfulHeists() > 0 && roll < 2) {
                triggerAmbush(level, state, primary, false);
                state.setPhase(RivalPhase.HUNTING);
                state.setNextEventTick(gameTime + 8400L);
            } else if (roll < 4) {
                // Challenge skirmish: short fight then taunt & flee!
                triggerAmbush(level, state, primary, true);
                state.setPhase(RivalPhase.HUNTING);
                state.setNextEventTick(gameTime + 6000L);
            } else {
                triggerStalkingEncounter(level, state, primary);
                state.setPhase(RivalPhase.SCOUTING);
                state.setNextEventTick(gameTime + 3600L);
            }
        } else {
            state.setNextEventTick(gameTime + 1200L);
        }
    }

    /**
     * Close-range (~15-23 blocks) sneaking horror stalking.
     */
    public static boolean triggerStalkingEncounter(ServerLevel level, PaleRivalState state, ServerPlayer player) {
        BlockPos spawnPos = findVantageSpot(level, player.blockPosition(), 15, 23);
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

        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.7f, 0.85f);
        player.displayClientMessage(
                Component.literal("Something is crouching nearby in the dark...").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                true
        );
        return true;
    }

    public static boolean triggerHeist(ServerLevel level, PaleRivalState state, BlockPos searchCenter) {
        BlockPos targetChest = HeistHelper.findNearbyLootTarget(level, searchCenter, 28);
        if (targetChest == null) {
            // Fall back to remembered remote base chests even if player is far away!
            return HeistHelper.executeRemoteBaseRaid(level, state);
        }

        BlockPos spawnPos = findVantageSpot(level, targetChest, 12, 20);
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

    public static boolean triggerAmbush(ServerLevel level, PaleRivalState state, ServerPlayer player, boolean challengeOnly) {
        BlockPos spawnPos = findVantageSpot(level, player.blockPosition(), 14, 22);
        if (spawnPos == null) return false;

        PaleRivalEntity rival = ModEntities.PALE_RIVAL.create(level, EntitySpawnReason.EVENT);
        if (rival == null) return false;
        rival.configureFromState(state, challengeOnly ? PaleRivalEntity.MODE_CHALLENGE : PaleRivalEntity.MODE_COMBAT);
        rival.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
        rival.setTarget(player);
        level.addFreshEntity(rival);
        state.setActiveRivalUuid(rival.getUUID());

        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 0.9f, 0.65f);
        player.sendSystemMessage(
                Component.literal("[Pale Shadow] " + state.getRivalName()
                        + (challengeOnly
                        ? " lunges from the shadows to test your skill!"
                        : " steps out of the dark to hunt you (" + state.getTierMaterialName() + " Tier)!"))
                        .withStyle(ChatFormatting.GOLD)
        );
        return true;
    }

    private static BlockPos findVantageSpot(ServerLevel level, BlockPos center, int minDist, int maxDist) {
        for (int i = 0; i < 20; i++) {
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
