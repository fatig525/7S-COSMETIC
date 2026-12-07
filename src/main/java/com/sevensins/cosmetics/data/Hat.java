package com.sevensins.cosmetics.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hat catalogue. Shared by server (validation) and client (rendering / GUI).
 * Geometry is defined in {@link com.sevensins.cosmetics.client.render.HatShapes}.
 */
public enum Hat {
    ROYAL_CROWN("royal_crown", "Royal Crown", "A crown fit for royalty.", Rarity.EPIC, 0xFFE8C14A, 0xFF7A3CFF),
    DARK_CROWN("dark_crown", "Dark Crown", "Forged in the abyss.", Rarity.EPIC, 0xFF1A1030, 0xFFB06BFF),
    PURPLE_CAP("purple_cap", "Purple Cap", "Simple and clean.", Rarity.COMMON, 0xFF5B2DB5, 0xFFB06BFF),
    GAMING_HEADPHONES("gaming_headphones", "Gaming Headphones", "Hear every footstep.", Rarity.UNCOMMON, 0xFF202030, 0xFFB06BFF),
    NEON_HEADPHONES("neon_headphones", "Neon Headphones", "Glows to the beat.", Rarity.RARE, 0xFF2A1A55, 0xFFFF4FD8),
    BLACK_SUNGLASSES("black_sunglasses", "Black Sunglasses", "Too cool for daylight.", Rarity.COMMON, 0xFF0C0C12, 0xFF3A3A4A),
    PURPLE_SUNGLASSES("purple_sunglasses", "Purple Sunglasses", "See the world in violet.", Rarity.UNCOMMON, 0xFF4B1FA0, 0xFFD6B8FF),
    CAT_EARS("cat_ears", "Cat Ears", "Purrfectly adorable.", Rarity.RARE, 0xFF15151D, 0xFFFFB8E6),
    DEVIL_HORNS("devil_horns", "Devil Horns", "Just a little mischievous.", Rarity.RARE, 0xFFC0182E, 0xFF5A0A14),
    ANGEL_HALO("angel_halo", "Angel Halo", "Hovers above your head.", Rarity.LEGENDARY, 0xFFFFE98A, 0xFFFFFFFF),
    DRAGON_HORNS("dragon_horns", "Dragon Horns", "Born from ancient flame.", Rarity.LEGENDARY, 0xFF8A6AFF, 0xFF2A1060),
    CYBER_HELMET("cyber_helmet", "Cyber Helmet", "Visor online.", Rarity.EPIC, 0xFF26263A, 0xFF7A3CFF),
    GALAXY_CROWN("galaxy_crown", "Galaxy Crown", "Stars orbit your head.", Rarity.MYTHIC, 0xFF2A0A6A, 0xFFFF4FD8),
    SEVENSINS_EXCLUSIVE("sevensins_exclusive", "7Sins Exclusive Hat", "A crown for the true player.", Rarity.MYTHIC, 0xFF120826, 0xFFB06BFF);

    public final String id;
    public final String displayName;
    public final String description;
    public final Rarity rarity;
    public final int primary;
    public final int accent;

    Hat(String id, String displayName, String description, Rarity rarity, int primary, int accent) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.rarity = rarity;
        this.primary = primary;
        this.accent = accent;
    }

    public static Hat byId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (Hat h : values()) if (h.id.equals(id)) return h;
        return null;
    }

    public static List<Hat> all() {
        List<Hat> l = new ArrayList<>(List.of(values()));
        return Collections.unmodifiableList(l);
    }
}
