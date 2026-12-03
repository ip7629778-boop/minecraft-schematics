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
    private static final long HEIST_COOLDOWN_DAY_TICKS = 8500L; // ~2-3 steals per Minecraft day (sleeping or awake!)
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

        // 3) Action-Packed Story Cycle (1-indexed day number: Day 1 = 1.0..1.99, Day 2 = 2.0..2.99, etc.)
        double dayNum = 1.0 + (Math.max(0L, dayTime - state.getCycleStartDayTime()) / (double) PaleRivalState.TICKS_PER_DAY);

        // End of Day 4 (dayNum >= 4.0): Generate the Hollow Enclave Compound automatically!
        if (dayNum >= 4.0 && state.getEnclavePos() == null) {
            BlockPos origin = state.getBasePos() != null ? state.getBasePos() : primary.blockPosition();
            EnclaveBuilder.ensureEnclaveExists(level, state, origin);
            primary.sendSystemMessage(
                    Component.literal("[Pale Shadow] Dark soul-smoke rises beyond the horizon — the Tier "
                            + state.getTier() + " (" + state.getTierMaterialName() + ") Hollow Enclave has been built.")
                            .withStyle(ChatFormatting.GOLD)
            );
        }

        // === CHAPTER 1: DAY 1 — SILENT STALKING (4-5 times/day, ZERO warnings!) ===
        if (dayNum < 2.0) {
            if (state.getPhase() != RivalPhase.SCOUTING) state.setPhase(RivalPhase.SCOUTING);
            if (gameTime < state.getNextEventTick()) return;
            if (!level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(56.0)).isEmpty()) {
                state.setNextEventTick(gameTime + 500L);
                return;
            }
            triggerStalkingEncounter(level, state, primary);
            // ~2200-2800 ticks (~1.8-2.3 min) => 4-5 silent stalking scares per normal day + continues through night!
            state.setNextEventTick(gameTime + 2200L + level.random.nextInt(600));
            return;
        }

        // === CHAPTER 2: DAYS 2 TO 4 — RANDOM SCARE-PUNCHES & CREEP MOMENTS (4-5 times/day, ZERO warnings!) ===
        if (dayNum < 5.0) {
            if (state.getPhase() != RivalPhase.SCOUTING) state.setPhase(RivalPhase.SCOUTING);
            if (gameTime < state.getNextEventTick()) return;
            if (!level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(56.0)).isEmpty()) {
                state.setNextEventTick(gameTime + 500L);
                return;
            }
            if (level.random.nextInt(10) < 6) {
                triggerScarePunch(level, state, primary);
            } else {
                triggerStalkingEncounter(level, state, primary);
            }
            // ~2200-2800 ticks => 4-5 scare-punch / creep moments per day (and night if awake!)
            state.setNextEventTick(gameTime + 2200L + level.random.nextInt(600));
            return;
        }

        // === CHAPTER 3: DAYS 5 TO 6.5 — CHALLENGING PHASE (~4 challenges per day!) ===
        if (dayNum < 6.5) {
            if (state.getPhase() != RivalPhase.HUNTING) {
                state.setPhase(RivalPhase.HUNTING);
                primary.sendSystemMessage(
                        Component.literal("[Pale Shadow] The shadows grow bold — " + state.getRivalName()
                                + " now steps out to challenge you!")
                                .withStyle(ChatFormatting.GOLD)
                );
            }
            if (gameTime < state.getNextEventTick()) return;
            if (!level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(64.0)).isEmpty()) {
                state.setNextEventTick(gameTime + 600L);
                return;
            }
            triggerAmbush(level, state, primary, true);
            // ~2600-3400 ticks (~2.2-2.8 min) => ~4 challenges per day!
            state.setNextEventTick(gameTime + 2600L + level.random.nextInt(800));
            return;
        }

        // === CHAPTER 4: DAY 7+ — STEALING PHASE (2-3 steals per Minecraft day until invasion!) ===
        if (state.getPhase() != RivalPhase.HEISTING) {
            state.setPhase(RivalPhase.HEISTING);
            primary.sendSystemMessage(
                    Component.literal("[Pale Shadow] Your chests are no longer safe — " + state.getRivalName()
                            + " has begun raiding your base until you invade the Hollow Enclave!")
                            .withStyle(ChatFormatting.GOLD)
            );
        }

        if (gameTime < state.getNextEventTick()) return;

        // 2-3 steals per Minecraft day (dayTime cooldown = 8500 ticks)
        BlockPos base = state.getBasePos();
        if ((base != null || !state.getKnownBaseChests().isEmpty())
                && (dayTime - state.getLastHeistDayTime()) >= HEIST_COOLDOWN_DAY_TICKS) {
            double distFromBase = base != null ? Math.sqrt(primary.blockPosition().distSqr(base)) : 999.0;
            if (distFromBase > 90.0) {
                if (HeistHelper.executeRemoteBaseRaid(level, state)) {
                    state.setNextEventTick(gameTime + 2400L);
                    return;
                }
            } else {
                BlockPos targetOrigin = base != null ? base : primary.blockPosition();
                if (triggerHeist(level, state, targetOrigin)) {
                    state.setNextEventTick(gameTime + 2400L);
                    return;
                }
            }
        }

        // Keep tension alive between raids with silent stalking or quick challenges
        if (level.getEntitiesOfClass(PaleRivalEntity.class, primary.getBoundingBox().inflate(64.0)).isEmpty()) {
            int roll = level.random.nextInt(3);
            if (roll == 0) {
                triggerAmbush(level, state, primary, true);
            } else if (roll == 1) {
                triggerScarePunch(level, state, primary);
            } else {
                triggerStalkingEncounter(level, state, primary);
            }
        }
        state.setNextEventTick(gameTime + 2400L + level.random.nextInt(800));
    }

    /**
     * Silent surprise scare-punch (NO warning sound before it strikes!).
     */
    public static boolean triggerScarePunch(ServerLevel level, PaleRivalState state, ServerPlayer player) {
        BlockPos spawnPos = findVantageSpot(level, player.blockPosition(), 7, 13);
        if (spawnPos == null) return false;

        PaleRivalEntity shadow = ModEntities.PALE_RIVAL.get().create(level, EntitySpawnReason.EVENT);
        if (shadow == null) return false;
        shadow.configureFromState(state, PaleRivalEntity.MODE_SCARE_PUNCH, false);
        shadow.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
        level.addFreshEntity(shadow);
        return true;
    }

    /**
     * Completely silent close-range stalking spawn (~14-22 blocks, NO text or audio warning!).
     */
    public static boolean triggerStalkingEncounter(ServerLevel level, PaleRivalState state, ServerPlayer player) {
        BlockPos spawnPos = findVantageSpot(level, player.blockPosition(), 14, 22);
        if (spawnPos == null) return false;

        if (level.random.nextInt(3) == 0) {
            ShadowScoutEntity scout = ModEntities.SHADOW_SCOUT.get().create(level, EntitySpawnReason.EVENT);
            if (scout == null) return false;
            scout.setEnclaveWatch(false);
            scout.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(scout);
        } else {
            PaleRivalEntity rival = ModEntities.PALE_RIVAL.get().create(level, EntitySpawnReason.EVENT);
            if (rival == null) return false;
            rival.configureFromState(state, PaleRivalEntity.MODE_STALKING);
            rival.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(rival);
            state.setActiveRivalUuid(rival.getUUID());
        }
        return true;
    }

    public static boolean triggerHeist(ServerLevel level, PaleRivalState state, BlockPos searchCenter) {
        BlockPos targetChest = HeistHelper.findNearbyLootTarget(level, searchCenter, 28);
        if (targetChest == null) {
            return HeistHelper.executeRemoteBaseRaid(level, state);
        }

        ServerPlayer nearbyPlayer = null;
        for (ServerPlayer sp : level.players()) {
            if (sp.blockPosition().closerThan(targetChest, 42.0)) {
                nearbyPlayer = sp;
                break;
            }
        }

        // Coordinated 2-Entity Heist whenever the player is around!
        // Entity 1 (Pale Rival) draws your attention & fights you, while
        // Entity 2 (Night Pilferer) slips through any door to raid your chest!
        if (nearbyPlayer != null) {
            BlockPos fighterSpawn = findVantageSpot(level, nearbyPlayer.blockPosition(), 10, 18);
            if (fighterSpawn == null) fighterSpawn = nearbyPlayer.blockPosition().offset(8, 0, 8);
            PaleRivalEntity distractor = ModEntities.PALE_RIVAL.get().create(level, EntitySpawnReason.EVENT);
            if (distractor != null) {
                distractor.configureFromState(state, PaleRivalEntity.MODE_CHALLENGE);
                distractor.moveTo(fighterSpawn.getX() + 0.5, fighterSpawn.getY(), fighterSpawn.getZ() + 0.5, 0f, 0f);
                distractor.setTarget(nearbyPlayer);
                level.addFreshEntity(distractor);
                state.setActiveRivalUuid(distractor.getUUID());
            }

            BlockPos thiefSpawn = findVantageSpot(level, targetChest, 10, 18);
            if (thiefSpawn == null) thiefSpawn = targetChest.offset(-8, 0, -8);
            NightPilfererEntity thief = ModEntities.NIGHT_PILFERER.get().create(level, EntitySpawnReason.EVENT);
            if (thief != null) {
                thief.setHeistTarget(targetChest, true); // Coordinated heist: won't panic-flee while partner distracts!
                thief.moveTo(thiefSpawn.getX() + 0.5, thiefSpawn.getY(), thiefSpawn.getZ() + 0.5, 0f, 0f);
                level.addFreshEntity(thief);
            }

            level.playSound(null, nearbyPlayer.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 0.85f, 0.7f);
            nearbyPlayer.sendSystemMessage(
                    Component.literal("[" + state.getRivalName() + "] \"Eyes on me — don't worry about your chests!\"")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC)
            );
            return true;
        }

        // Unattended nearby base: solo stealth raider slips through any door
        BlockPos spawnPos = findVantageSpot(level, targetChest, 12, 20);
        if (spawnPos == null) spawnPos = targetChest.offset(10, 0, 10);

        if (state.getTier() >= 2 && level.random.nextBoolean()) {
            NightPilfererEntity pilferer = ModEntities.NIGHT_PILFERER.get().create(level, EntitySpawnReason.EVENT);
            if (pilferer == null) return false;
            pilferer.setHeistTarget(targetChest, false);
            pilferer.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0f, 0f);
            level.addFreshEntity(pilferer);
        } else {
            PaleRivalEntity rival = ModEntities.PALE_RIVAL.get().create(level, EntitySpawnReason.EVENT);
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

        PaleRivalEntity rival = ModEntities.PALE_RIVAL.get().create(level, EntitySpawnReason.EVENT);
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
