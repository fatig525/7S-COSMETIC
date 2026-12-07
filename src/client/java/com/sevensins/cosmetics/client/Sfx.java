package com.sevensins.cosmetics.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.random.Random;

/**
 * All sound playback. Uses only built-in Minecraft sound events (no bundled audio files), so there
 * is nothing to license. Overloads accept both SoundEvent and RegistryEntry constants.
 */
public final class Sfx {
    private Sfx() {}

    private static final Random RNG = Random.create();

    // ---- UI (respects the global UI sound toggle) -------------------------------------------

    public static void ui(RegistryEntry<SoundEvent> s, float pitch, float vol) {
        if (!ClientConfig.get().uiSound) return;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, pitch, vol));
    }

    public static void ui(SoundEvent s, float pitch, float vol) {
        if (!ClientConfig.get().uiSound) return;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, pitch, vol));
    }

    public static void menuOpen() { ui(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 0.8f); }

    public static void menuClose() { ui(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.55f, 0.7f); }

    public static void hover() { ui(SoundEvents.UI_BUTTON_CLICK, 1.9f, 0.12f); }

    public static void click() { ui(SoundEvents.UI_BUTTON_CLICK, 1.2f, 0.6f); }

    public static void equip() { ui(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.3f, 0.8f); }

    public static void unequip() { ui(SoundEvents.BLOCK_AMETHYST_BLOCK_STEP, 0.7f, 0.9f); }

    public static void previewStart() { ui(SoundEvents.BLOCK_PORTAL_TRIGGER, 1.1f, 0.25f); }

    // ---- World (caller already checked the per-animation sound toggle) -----------------------

    public static void at(SoundEvent s, double x, double y, double z, float vol, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.getSoundManager().play(new PositionedSoundInstance(s, SoundCategory.PLAYERS, vol, pitch, RNG, x, y, z));
    }

    public static void at(RegistryEntry<SoundEvent> s, double x, double y, double z, float vol, float pitch) {
        at(s.value(), x, y, z, vol, pitch);
    }
}
