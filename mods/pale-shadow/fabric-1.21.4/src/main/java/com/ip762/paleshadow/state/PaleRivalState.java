package com.ip762.paleshadow.state;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent world-level brain for the Pale Rival and their Hollow Enclave.
 * Supports 4 escalating combat tiers:
 *   Tier 1: Wooden Sword (no shield)
 *   Tier 2: Iron Sword + Shield
 *   Tier 3: Diamond Sword + Shield
 *   Tier 4: Netherite Sword + Shield (until permanently banished)
 */
public class PaleRivalState extends SavedData {
    private static final String DATA_NAME = "paleshadow_rival_state";

    private static final String[] RIVAL_NAMES = {
            "Vaelen the Pale",
            "Morrow the Watcher",
            "Sable of the Hollow",
            "Kaelith the Unseen",
            "Nyxen the Ashen",
            "Orrin the Veiled"
    };

    public static final Factory<PaleRivalState> FACTORY = new Factory<>(
            PaleRivalState::new,
            PaleRivalState::load,
            null
    );

    private String rivalName = RIVAL_NAMES[0];
    private int generation = 1;
    private int tier = 1; // 1=Wood, 2=Iron, 3=Diamond, 4=Netherite
    private int defeats = 0;
    private int successfulHeists = 0;
    private RivalPhase phase = RivalPhase.DORMANT;

    private long nextEventTick = 0L;
    private long lastHeistTick = -40000L;
    private long respawnTick = 0L;

    private BlockPos basePos = null;
    private BlockPos enclavePos = null;
    private BlockPos vaultChestPos = null;
    private int builtEnclaveTier = 0;

    private UUID activeRivalUuid = null;
    private final List<ItemStack> stolenVault = new ArrayList<>();
    private final Set<Long> knownBaseChests = new HashSet<>();
    private final Set<Long> wardedChests = new HashSet<>();
    private final Set<Long> decoyChests = new HashSet<>();
    private final Map<Long, Long> activeSnares = new HashMap<>();
    private final CombatMemory combatMemory = new CombatMemory();

    public static PaleRivalState get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public String getRivalName() {
        return rivalName;
    }

    public int getGeneration() {
        return generation;
    }

    public int getTier() {
        return tier;
    }

    public String getTierMaterialName() {
        return switch (tier) {
            case 1 -> "Wood";
            case 2 -> "Iron";
            case 3 -> "Diamond";
            default -> "Netherite";
        };
    }

    public int getDefeats() {
        return defeats;
    }

    public int getSuccessfulHeists() {
        return successfulHeists;
    }

    public RivalPhase getPhase() {
        return phase;
    }

    public void setPhase(RivalPhase phase) {
        this.phase = phase;
        setDirty();
    }

    public long getNextEventTick() {
        return nextEventTick;
    }

    public void setNextEventTick(long tick) {
        this.nextEventTick = tick;
        setDirty();
    }

    public long getLastHeistTick() {
        return lastHeistTick;
    }

    public void setLastHeistTick(long tick) {
        this.lastHeistTick = tick;
        setDirty();
    }

    public long getRespawnTick() {
        return respawnTick;
    }

    public BlockPos getBasePos() {
        return basePos;
    }

    public void setBasePos(BlockPos pos) {
        this.basePos = pos;
        setDirty();
    }

    public BlockPos getEnclavePos() {
        return enclavePos;
    }

    public void setEnclavePos(BlockPos pos, BlockPos vaultPos, int tierBuilt) {
        this.enclavePos = pos;
        this.vaultChestPos = vaultPos;
        this.builtEnclaveTier = tierBuilt;
        setDirty();
    }

    public BlockPos getVaultChestPos() {
        return vaultChestPos;
    }

    public int getBuiltEnclaveTier() {
        return builtEnclaveTier;
    }

    public UUID getActiveRivalUuid() {
        return activeRivalUuid;
    }

    public void setActiveRivalUuid(UUID uuid) {
        this.activeRivalUuid = uuid;
        setDirty();
    }

    public CombatMemory getCombatMemory() {
        return combatMemory;
    }

    public List<ItemStack> getStolenVault() {
        return stolenVault;
    }

    public Set<Long> getKnownBaseChests() {
        return knownBaseChests;
    }

    public void rememberBaseChest(BlockPos pos) {
        if (knownBaseChests.size() < 48 && knownBaseChests.add(pos.asLong())) {
            setDirty();
        }
    }

    public void forgetBaseChest(BlockPos pos) {
        if (knownBaseChests.remove(pos.asLong())) {
            setDirty();
        }
    }

    public void pruneDistantBaseChests(BlockPos newBase, double maxDist) {
        double maxSq = maxDist * maxDist;
        boolean removed = knownBaseChests.removeIf(packed -> BlockPos.of(packed).distSqr(newBase) > maxSq);
        if (removed) {
            setDirty();
        }
    }

    public void clearEnclaveForRelocation() {
        this.enclavePos = null;
        this.vaultChestPos = null;
        this.builtEnclaveTier = 0;
        this.activeRivalUuid = null;
        setDirty();
    }

    public void addStolenItem(ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack copy = stack.copy();
        for (ItemStack existing : stolenVault) {
            if (ItemStack.isSameItemSameComponents(existing, copy) && existing.getCount() < existing.getMaxStackSize()) {
                int space = existing.getMaxStackSize() - existing.getCount();
                int move = Math.min(space, copy.getCount());
                existing.grow(move);
                copy.shrink(move);
                if (copy.isEmpty()) break;
            }
        }
        if (!copy.isEmpty() && stolenVault.size() < 54) {
            stolenVault.add(copy);
        }
        setDirty();
    }

    public List<ItemStack> drainStolenVault() {
        List<ItemStack> out = new ArrayList<>(stolenVault.size());
        for (ItemStack s : stolenVault) {
            if (!s.isEmpty()) out.add(s.copy());
        }
        stolenVault.clear();
        setDirty();
        return out;
    }

    public void recordHeistCompleted(long gameTime) {
        this.successfulHeists++;
        this.lastHeistTick = gameTime;
        setDirty();
    }

    public void recordRivalDefeated(long gameTime, RandomSource random) {
        this.defeats++;
        this.activeRivalUuid = null;
        this.combatMemory.decaySlightly();
        if (this.phase != RivalPhase.BANISHED) {
            this.phase = RivalPhase.RECOVERING;
            this.respawnTick = gameTime + 48000L; // 2 in-game days
        }
        setDirty();
    }

    public void riseNextGeneration(RandomSource random) {
        this.generation++;
        // Escalates cleanly: Tier 1 (Wood) -> Tier 2 (Iron) -> Tier 3 (Diamond) -> Tier 4 (Netherite)
        this.tier = Math.min(4, 1 + this.defeats);
        this.rivalName = RIVAL_NAMES[(this.generation - 1) % RIVAL_NAMES.length];
        this.phase = RivalPhase.SCOUTING;
        this.enclavePos = null;
        this.vaultChestPos = null;
        this.builtEnclaveTier = 0;
        this.activeRivalUuid = null;
        setDirty();
    }

    public void banishPermanently() {
        this.phase = RivalPhase.BANISHED;
        this.activeRivalUuid = null;
        setDirty();
    }

    public void resetWorldRival(RandomSource random) {
        this.generation = 1;
        this.tier = 1;
        this.defeats = 0;
        this.successfulHeists = 0;
        this.rivalName = RIVAL_NAMES[random.nextInt(RIVAL_NAMES.length)];
        this.phase = RivalPhase.SCOUTING;
        this.nextEventTick = 0L;
        this.lastHeistTick = -40000L;
        this.respawnTick = 0L;
        this.enclavePos = null;
        this.vaultChestPos = null;
        this.builtEnclaveTier = 0;
        this.activeRivalUuid = null;
        this.combatMemory.reset();
        setDirty();
    }

    public boolean isWardedChest(BlockPos pos) {
        return wardedChests.contains(pos.asLong());
    }

    public void addWardedChest(BlockPos pos) {
        wardedChests.add(pos.asLong());
        setDirty();
    }

    public void removeWardedChest(BlockPos pos) {
        if (wardedChests.remove(pos.asLong())) setDirty();
    }

    public boolean isDecoyChest(BlockPos pos) {
        return decoyChests.contains(pos.asLong());
    }

    public void addDecoyChest(BlockPos pos) {
        decoyChests.add(pos.asLong());
        setDirty();
    }

    public void removeDecoyChest(BlockPos pos) {
        if (decoyChests.remove(pos.asLong())) setDirty();
    }

    public void addEnderSnare(BlockPos pos, long expiryTick) {
        activeSnares.put(pos.asLong(), expiryTick);
        setDirty();
    }

    public boolean isInsideEnderSnare(BlockPos pos, long currentTick) {
        boolean changed = false;
        boolean inside = false;
        Iterator<Map.Entry<Long, Long>> it = activeSnares.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Long> entry = it.next();
            if (entry.getValue() <= currentTick) {
                it.remove();
                changed = true;
                continue;
            }
            BlockPos snarePos = BlockPos.of(entry.getKey());
            if (snarePos.closerThan(pos, 24.0)) {
                inside = true;
            }
        }
        if (changed) setDirty();
        return inside;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString("rivalName", rivalName);
        tag.putInt("generation", generation);
        tag.putInt("tier", tier);
        tag.putInt("defeats", defeats);
        tag.putInt("successfulHeists", successfulHeists);
        tag.putString("phase", phase.name());
        tag.putLong("nextEventTick", nextEventTick);
        tag.putLong("lastHeistTick", lastHeistTick);
        tag.putLong("respawnTick", respawnTick);
        tag.putInt("builtEnclaveTier", builtEnclaveTier);

        if (basePos != null) tag.putLong("basePos", basePos.asLong());
        if (enclavePos != null) tag.putLong("enclavePos", enclavePos.asLong());
        if (vaultChestPos != null) tag.putLong("vaultChestPos", vaultChestPos.asLong());
        if (activeRivalUuid != null) tag.putUUID("activeRivalUuid", activeRivalUuid);

        ListTag vaultTag = new ListTag();
        for (ItemStack stack : stolenVault) {
            if (!stack.isEmpty()) {
                Tag saved = stack.saveOptional(registries);
                if (saved instanceof CompoundTag ct) {
                    vaultTag.add(ct);
                }
            }
        }
        tag.put("stolenVault", vaultTag);

        tag.put("knownBaseChests", new LongArrayTag(knownBaseChests.stream().mapToLong(Long::longValue).toArray()));
        tag.put("wardedChests", new LongArrayTag(wardedChests.stream().mapToLong(Long::longValue).toArray()));
        tag.put("decoyChests", new LongArrayTag(decoyChests.stream().mapToLong(Long::longValue).toArray()));

        ListTag snaresTag = new ListTag();
        for (Map.Entry<Long, Long> e : activeSnares.entrySet()) {
            CompoundTag st = new CompoundTag();
            st.putLong("pos", e.getKey());
            st.putLong("exp", e.getValue());
            snaresTag.add(st);
        }
        tag.put("activeSnares", snaresTag);
        tag.put("combatMemory", combatMemory.save());
        return tag;
    }

    public static PaleRivalState load(CompoundTag tag, HolderLookup.Provider registries) {
        PaleRivalState state = new PaleRivalState();
        if (tag.contains("rivalName")) state.rivalName = tag.getString("rivalName");
        state.generation = Math.max(1, tag.getInt("generation"));
        state.tier = Math.max(1, Math.min(4, tag.getInt("tier")));
        state.defeats = tag.getInt("defeats");
        state.successfulHeists = tag.getInt("successfulHeists");
        state.phase = RivalPhase.fromName(tag.getString("phase"));
        state.nextEventTick = tag.getLong("nextEventTick");
        state.lastHeistTick = tag.getLong("lastHeistTick");
        state.respawnTick = tag.getLong("respawnTick");
        state.builtEnclaveTier = tag.getInt("builtEnclaveTier");

        if (tag.contains("basePos")) state.basePos = BlockPos.of(tag.getLong("basePos"));
        if (tag.contains("enclavePos")) state.enclavePos = BlockPos.of(tag.getLong("enclavePos"));
        if (tag.contains("vaultChestPos")) state.vaultChestPos = BlockPos.of(tag.getLong("vaultChestPos"));
        if (tag.hasUUID("activeRivalUuid")) state.activeRivalUuid = tag.getUUID("activeRivalUuid");

        ListTag vaultTag = tag.getList("stolenVault", Tag.TAG_COMPOUND);
        for (int i = 0; i < vaultTag.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(registries, vaultTag.getCompound(i));
            if (!stack.isEmpty()) state.stolenVault.add(stack);
        }

        for (long l : tag.getLongArray("knownBaseChests")) state.knownBaseChests.add(l);
        for (long l : tag.getLongArray("wardedChests")) state.wardedChests.add(l);
        for (long l : tag.getLongArray("decoyChests")) state.decoyChests.add(l);

        ListTag snaresTag = tag.getList("activeSnares", Tag.TAG_COMPOUND);
        for (int i = 0; i < snaresTag.size(); i++) {
            CompoundTag st = snaresTag.getCompound(i);
            state.activeSnares.put(st.getLong("pos"), st.getLong("exp"));
        }

        if (tag.contains("combatMemory")) {
            state.combatMemory.load(tag.getCompound("combatMemory"));
        }
        return state;
    }
}
