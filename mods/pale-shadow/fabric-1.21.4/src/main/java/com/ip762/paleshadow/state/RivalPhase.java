package com.ip762.paleshadow.state;

public enum RivalPhase {
    DORMANT("Dormant", "Quietly watching from afar while you establish your first shelter."),
    SCOUTING("Scouting", "Perched on ridges and tree lines at dusk, mapping your base."),
    HEISTING("Infiltrating", "Slipping into your base perimeter to raid unlocked chests."),
    HUNTING("Hunting", "Actively stalking your trail for an adaptive PvP ambush."),
    RECOVERING("Regrouping", "Fallen in battle — a stronger, adapted rival is rising elsewhere."),
    BANISHED("Banished", "Permanently sealed from this world by the Seal of Banishment.");

    private final String displayName;
    private final String summary;

    RivalPhase(String displayName, String summary) {
        this.displayName = displayName;
        this.summary = summary;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSummary() {
        return summary;
    }

    public static RivalPhase fromName(String raw) {
        for (RivalPhase phase : values()) {
            if (phase.name().equalsIgnoreCase(raw)) {
                return phase;
            }
        }
        return DORMANT;
    }
}
