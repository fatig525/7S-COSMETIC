package com.sevensins.cosmetics.data;

public enum Rarity {
    COMMON("Common", 0xFFB8B8C8),
    UNCOMMON("Uncommon", 0xFF7BE0A0),
    RARE("Rare", 0xFF5AA9FF),
    EPIC("Epic", 0xFFB06BFF),
    LEGENDARY("Legendary", 0xFFFFB347),
    MYTHIC("Mythic", 0xFFFF4FD8);

    public final String label;
    public final int color;

    Rarity(String label, int color) {
        this.label = label;
        this.color = color;
    }

    /** Higher rarity pulses its glow faster/stronger. */
    public float glowStrength() {
        return 0.25f + ordinal() * 0.15f;
    }
}
