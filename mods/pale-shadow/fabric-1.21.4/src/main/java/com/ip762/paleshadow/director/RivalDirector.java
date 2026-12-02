package com.ip762.paleshadow.director;

import com.ip762.paleshadow.entity.EnclaveWardenEntity;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Story-driven Overworld Director ticking once per second.
 *
 * Per-Tier Campaign Timeline (repeats Wood -> Iron -> Diamond -> Netherite until banished):
 *   - Cycle Days 0..1: Quiet build-up (DORMANT)
 *   - Cycle Days 2..3: Stalking Phase ONLY (close-range sneaking horror ~15-23 blocks)
 *   - Cycle Day 4:     Hollow Enclave compound spawns automatically (higher loot & traps per tier)
 *   - Cycle Days 5..7: Challenging Phase (brief hit-and-run PvP challenges + taunts)
 *   - Cycle Day 8+:    Stealing Phase (continuous remote & live raids until player invades the base!)
 *   - After Defeat:    3-4 day breather (84,000 ticks) -> old base guards despawn -> next tier begins fresh cycle!
 *   - After Player Death in Invasion: 1-day Reinforce Window (24,000 ticks) with random 1-2 punch scare appearances!
 */
public final class RivalDirector {
    private static final long HEIST_COOLDOWN_TICKS = 28000L; // ~1.15 days between steals during Stealing Phase
    private static int tickAccumulator = 0;

    private RivalDirector() {
    }

    public static void onPlayerDied(ServerPlayer player, DamageSource source) {
        ServerLevel level = player.serverLevel();
        PaleRivalState state = PaleRivalState.get(level);
        if (state.getPhase() == RivalPhase.BANISHED) return;

        boolean killedByFaction = source.getEntity() instanceof PaleRivalEntity
                || source.getEntity() instanceof EnclaveWardenEntity
                || source.getEntity() instanceof ShadowScoutEntity
                || source.getEntity() instanceof NightPilfererEntity;
        boolean diedNearEnclave = state.getEnclavePos() != null
                && player.blockPosition().closerThan(state.getEnclavePos(), 64.0);

        if (killedByFaction || diedNearEnclave) {
            state.startReinforceWindow(level.getGameTime());

            // Reset compound invasion alert so defenders return to guard posts while player reinforces
            if (state.getEnclavePos() != null) {
                AABB area = new AABB(state.getEnclavePos()).inflate(64.0);
                for (ShadowScoutEntity s : level.getEntitiesOfClass(ShadowScoutEntity.class, area)) s.resetCompoundAlert();
                for (EnclaveWardenEntity w : level.getEntitiesOfClass(EnclaveWardenEntity.class, area)) w.resetCompoundAlert();
                for (PaleRivalEntity r : level.getEntitiesOfClass(PaleRivalEntity.class, area)) r.resetCompoundAlert();
            }

            player.sendSystemMessage(
                    Component.literal("[Pale Shadow] You fell in the clash — you have 1 in-game day to reinforce before full raids resume. Watch your back in the shadows...")
                            .withStyle(ChatFormatting.GOLD)
            );
        }
    }

    public static void onOverworldTick(ServerLevel level) {
        tickAccumulator++;
        if (tickAccumulator < 20) return;
        tickAccumulator = 0;

        if (level.players().isEmpty()) return;

        PaleRivalState state = PaleRivalState.get(level);
        if (state.getPhase() == RivalPhase.BANISHED) return;

        long gameTime = level.getGameTime();
        long dayTime = level.getDayTime();
        ServerPlayer primary = level.players().getFirst();

        // Sync stolen loot into the Hollow Enclave Vault whenever loaded
        if (state.getEnclavePos() != null && !state.getStolenVault().isEmpty()) {
            EnclaveBuilder.syncVaultContents(level, state);
        }

        // Track player base anchor, remember chests, and auto-relocate Enclave if player moves >1500 blocks away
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

        // 1) Post-Defeat 3-4 Day Breather (RECOVERING): peaceful looting & gear-up before next tier rises!
        if (state.getPhase() == RivalPhase.RECOVERING) {
            if (gameTime >= state.getRespawnTick()) {
                state.riseNextGeneration(dayTime, level.random);
                primary.sendSystemMessage(
                        Component.literal("[Pale Shadow] Your peace ends... " + state.getRivalName()
                                + " (Tier " + state.getTier() + " — " + state.getTierMaterialName()
                                + ") has claimed the shadows. Old guards vanish; their next stalking cycle begins soon.")
                                .withStyle(ChatFormatting.GOLD)
                );
            }
            return;
        }

        // 2) 1-Day Reinforce Window after Player Death during Invasion:
        //    No full raids/ambushes — only eerie random 1-2 punch scare appearances!
        if (state.isInReinforceWindow(gameTime)) {
            if (gameTime >= state.getNextScarePunchTick()) {
                triggerScarePunch(level, state, primary);
                state.setNextScarePunchTick(gameTime + 2600L + level.random.nextInt(2200));
            }
            return;
        }

        // 3) Day-Based Campaign Story Cycle (repeats cleanly for Wood -> Iron -> Diamond -> Netherite!)
        long cycleDay = state.getCycleDay(dayTime);

        // Days 0..1 of cycle: quiet opening prep
        if (cycleDay < 2) {
            if (state.getPhase() != RivalPhase.DORMANT) {
                state.setPhase(RivalPhase.DORMANT);
            }
            return;
        }

        // End of Day 4 (cycleDay >= 4): Generate the Hollow Enclave Compound automatically!
        if (cycleDay >= 4 && state.getEnclavePos() == null) {
            BlockPos origin = state.getBasePos() != null ? state.getBasePos() : primary.blockPosition();
            EnclaveBuilder.ensureEnclaveExists(level, state, origin);
            primary.sendSystemMessage(
                    Component.literal("[Pale Shadow] On Day " + (cycleDay + 1) + ", dark soul-smoke rises beyond the horizon — the Tier "
                            + state.getTier() + " (" + state.getTierMaterialName() + ") Hollow Enclave has been built.")
                            .withStyle(ChatFormatting.GOLD)
            );
        }

        // Determine active story chapter from cycleDay
        if (cycleDay < 5) {
            // === PHASE 1: STALKING PHASE (Days 2 to 4) ===
            if (state.getPhase() != RivalPhase.SCOUTING) state.setPhase(RivalPhase.SCOUTING);
            if (gameTime < state.getNextEventTick()) return;
            if (!level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(64.0)).isEmpty()) {
                state.setNextEventTick(gameTime + 800L);
                return;
            }
            triggerStalkingEncounter(level, state, primary);
            state.setNextEventTick(gameTime + 2800L + level.random.nextInt(1600));
            return;
        }

        if (cycleDay < 8) {
            // === PHASE 2: CHALLENGING PHASE (Days 5 to 7/8) ===
            if (state.getPhase() != RivalPhase.HUNTING) {
                state.setPhase(RivalPhase.HUNTING);
                primary.sendSystemMessage(
                        Component.literal("[Pale Shadow] The watching turns bold — " + state.getRivalName()
                                + " now steps out to challenge you in hit-and-run skirmishes!")
                                .withStyle(ChatFormatting.GOLD)
                );
            }
            if (gameTime < state.getNextEventTick()) return;
            if (!level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(72.0)).isEmpty()) {
                state.setNextEventTick(gameTime + 1000L);
                return;
            }
            if (level.random.nextInt(3) == 0) {
                triggerStalkingEncounter(level, state, primary);
            } else {
                triggerAmbush(level, state, primary, true); // Challenge skirmish -> fight briefly, taunt & flee!
            }
            state.setNextEventTick(gameTime + 4200L + level.random.nextInt(1800));
            return;
        }

        // === PHASE 3: STEALING PHASE (Day 8+ until Player invades & defeats them!) ===
        if (state.getPhase() != RivalPhase.HEISTING) {
            state.setPhase(RivalPhase.HEISTING);
            primary.sendSystemMessage(
                    Component.literal("[Pale Shadow] Your chests are no longer safe — " + state.getRivalName()
                            + " has begun raiding your base until you invade the Hollow Enclave!")
                            .withStyle(ChatFormatting.GOLD)
            );
        }

        if (gameTime < state.getNextEventTick()) return;

        // 3a) Prioritize raiding unlocked base chests (works BOTH far away exploring AND nearby!)
        BlockPos base = state.getBasePos();
        if ((base != null || !state.getKnownBaseChests().isEmpty())
                && (gameTime - state.getLastHeistTick()) >= HEIST_COOLDOWN_TICKS) {
            double distFromBase = base != null ? Math.sqrt(primary.blockPosition().distSqr(base)) : 999.0;
            if (distFromBase > 90.0) {
                if (HeistHelper.executeRemoteBaseRaid(level, state)) {
                    state.setNextEventTick(gameTime + 4800L);
                    return;
                }
            } else {
                BlockPos targetOrigin = base != null ? base : primary.blockPosition();
                if (triggerHeist(level, state, targetOrigin)) {
                    state.setNextEventTick(gameTime + 4800L);
                    return;
                }
            }
        }

        // 3b) Keep tension alive between heists with stalking or challenge skirmishes (full PvP till death is reserved for invasion!)
        if (level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(72.0)).isEmpty()) {
            if (level.random.nextBoolean()) {
                triggerStalkingEncounter(level, state, primary);
            } else {
                triggerAmbush(level, state, primary, true);
            }
        }
        state.setNextEventTick(gameTime + 4800L + level.random.nextInt(1800));
    }

    public static boolean triggerScarePunch(ServerLevel level, PaleRivalState state, ServerPlayer player) {
        BlockPos spawnPos = findVantageSpot(level, player.blockPosition(), 7, 13);
        if (spawnPos == null) return false;

        PaleRivalEntity shadow = ModEntities.PALE_RIVAL.create(level, EntitySpawnReason.EVENT);
        if (shadow == null) return false;
        shadow.configureFromState(state, PaleRivalEntity.MODE_SCARE_PUNCH, false);
        shadow.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
        level.addFreshEntity(shadow);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.9f, 1.05f);
        return true;
    }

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
                        ? " lunges from the shadows to challenge you!"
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
}
