package com.ip762.paleshadow.state;

import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;

/**
 * Tracks how the player damages and defeats the Pale Rival so future
 * encounters dynamically counter the player's dominant tactics.
 */
public class CombatMemory {
    private float fireDamage;
    private float rangedDamage;
    private float meleeDamage;
    private float environmentalDamage;

    public void recordDamage(String category, float amount) {
        if (amount <= 0f) return;
        switch (category) {
            case "fire" -> fireDamage += amount;
            case "ranged" -> rangedDamage += amount;
            case "melee" -> meleeDamage += amount;
            default -> environmentalDamage += amount;
        }
    }

    public void decaySlightly() {
        fireDamage *= 0.72f;
        rangedDamage *= 0.72f;
        meleeDamage *= 0.72f;
        environmentalDamage *= 0.72f;
    }

    public boolean hasFireAdaptation() {
        return fireDamage >= 16.0f;
    }

    public boolean hasRangedAdaptation() {
        return rangedDamage >= 18.0f;
    }

    public boolean hasMeleeAdaptation() {
        return meleeDamage >= 24.0f;
    }

    public boolean hasEnvironmentAdaptation() {
        return environmentalDamage >= 14.0f;
    }

    public List<String> getActiveAdaptationNames() {
        List<String> list = new ArrayList<>();
        if (hasFireAdaptation()) list.add("Ashen Ward (Fire Resistance)");
        if (hasRangedAdaptation()) list.add("Gale Guard (Shield & Pearl Flanks)");
        if (hasMeleeAdaptation()) list.add("Shroud Step (Smoke Evade & Counter-Crit)");
        if (hasEnvironmentAdaptation()) list.add("Depth Strider (Hazard Mobility)");
        return list;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("fire", fireDamage);
        tag.putFloat("ranged", rangedDamage);
        tag.putFloat("melee", meleeDamage);
        tag.putFloat("env", environmentalDamage);
        return tag;
    }

    public void load(CompoundTag tag) {
        this.fireDamage = tag.getFloat("fire");
        this.rangedDamage = tag.getFloat("ranged");
        this.meleeDamage = tag.getFloat("melee");
        this.environmentalDamage = tag.getFloat("env");
    }

    public void reset() {
        this.fireDamage = 0f;
        this.rangedDamage = 0f;
        this.meleeDamage = 0f;
        this.environmentalDamage = 0f;
    }
}
