package com.sevensins.cosmetics.client;

import com.sevensins.cosmetics.data.Hat;
import com.sevensins.cosmetics.data.KillAnim;
import com.sevensins.cosmetics.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What every player (as known from the server) has equipped, plus the local GUI hat override. */
public final class ClientLoadouts {
    private ClientLoadouts() {}

    private static final Map<UUID, Hat> HATS = new HashMap<>();
    private static final Map<UUID, KillAnim> ANIMS = new HashMap<>();

    /** While the GUI is open, the hat being previewed (may not be equipped). Null = no override. */
    private static Hat previewHat;
    private static boolean previewActive;

    public static void apply(UUID id, String hat, String anim) {
        Hat h = Hat.byId(hat);
        KillAnim a = KillAnim.byId(anim);
        if (h == null) HATS.remove(id); else HATS.put(id, h);
        if (a == null) ANIMS.remove(id); else ANIMS.put(id, a);
    }

    public static void clear() {
        HATS.clear();
        ANIMS.clear();
        previewActive = false;
        previewHat = null;
    }

    public static Hat hatOf(UUID id) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (previewActive && mc.player != null && mc.player.getUuid().equals(id)) return previewHat;
        return HATS.get(id);
    }

    public static KillAnim animOf(UUID id) {
        return ANIMS.get(id);
    }

    public static void setPreview(boolean active, Hat hat) {
        previewActive = active;
        previewHat = hat;
    }

    /** Equip locally (instant feedback) and tell the server. */
    public static void equipLocal(Hat hat, KillAnim anim) {
        ClientConfig cfg = ClientConfig.get();
        cfg.hat = hat == null ? "" : hat.id;
        cfg.anim = anim == null ? "" : anim.id;
        ClientConfig.save();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) apply(mc.player.getUuid(), cfg.hat, cfg.anim);
        sendToServer();
    }

    public static void sendToServer() {
        ClientConfig cfg = ClientConfig.get();
        if (ClientPlayNetworking.canSend(Payloads.EquipC2S.ID)) {
            ClientPlayNetworking.send(new Payloads.EquipC2S(cfg.hat, cfg.anim));
        }
    }
}
