package com.sevensins.cosmetics.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sevensins.cosmetics.SevenSinsCosmetics;
import com.sevensins.cosmetics.data.KillAnim;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Persistent client settings (config/sevensins-cosmetics.json). */
public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sevensins-cosmetics.json");

    public static final int QUALITY_LOW = 0, QUALITY_MEDIUM = 1, QUALITY_HIGH = 2;

    public static final class AnimSettings {
        public boolean sound = true;
        public boolean visual = true;
        /** 0.5x .. 1.5x of the default duration. */
        public float duration = 1.0f;
    }

    public String hat = "";
    public String anim = "";
    public boolean uiSound = true;
    public int quality = QUALITY_MEDIUM;
    public Map<String, AnimSettings> animSettings = new HashMap<>();

    private static ClientConfig instance = new ClientConfig();

    public static ClientConfig get() {
        return instance;
    }

    public AnimSettings settingsFor(KillAnim a) {
        return animSettings.computeIfAbsent(a.id, k -> new AnimSettings());
    }

    /** Particle multiplier derived from the quality setting. */
    public float particleScale() {
        return switch (quality) {
            case QUALITY_LOW -> 0.35f;
            case QUALITY_HIGH -> 1.0f;
            default -> 0.65f;
        };
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader r = Files.newBufferedReader(FILE)) {
            ClientConfig c = GSON.fromJson(r, ClientConfig.class);
            if (c != null) {
                if (c.animSettings == null) c.animSettings = new HashMap<>();
                if (c.hat == null) c.hat = "";
                if (c.anim == null) c.anim = "";
                c.quality = Math.max(0, Math.min(2, c.quality));
                instance = c;
            }
        } catch (Exception e) {
            SevenSinsCosmetics.LOGGER.warn("Could not read config, using defaults", e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                GSON.toJson(instance, w);
            }
        } catch (IOException e) {
            SevenSinsCosmetics.LOGGER.warn("Could not save config", e);
        }
    }
}
