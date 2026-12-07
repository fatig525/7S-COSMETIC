package com.sevensins.cosmetics.data;

public enum KillAnim {
    OCTOPUS("octopus", "Giant Octopus", "Abyssal Pull — a purple portal opens and tentacles drag the target into the deep.", Rarity.LEGENDARY, 4.6f),
    BLACK_HOLE("black_hole", "Black Hole", "Void Consumption — gravity bends and the target is swallowed by the void.", Rarity.MYTHIC, 4.8f),
    CRYSTAL("crystal", "Purple Crystal", "Crystal Execution — the target is encased in crystal and shatters.", Rarity.EPIC, 4.2f);

    public final String id;
    public final String displayName;
    public final String description;
    public final Rarity rarity;
    /** Default duration in seconds. */
    public final float baseDuration;

    KillAnim(String id, String displayName, String description, Rarity rarity, float baseDuration) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.rarity = rarity;
        this.baseDuration = baseDuration;
    }

    public static KillAnim byId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (KillAnim a : values()) if (a.id.equals(id)) return a;
        return null;
    }
}
