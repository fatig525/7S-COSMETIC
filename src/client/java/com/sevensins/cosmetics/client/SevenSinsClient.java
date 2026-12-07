package com.sevensins.cosmetics.client;

import com.sevensins.cosmetics.SevenSinsCosmetics;
import com.sevensins.cosmetics.client.fx.ClientFx;
import com.sevensins.cosmetics.client.gui.CosmeticsScreen;
import com.sevensins.cosmetics.client.render.HatFeatureRenderer;
import com.sevensins.cosmetics.data.KillAnim;
import com.sevensins.cosmetics.net.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class SevenSinsClient implements ClientModInitializer {
    private static KeyBinding openKey;

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void onInitializeClient() {
        ClientConfig.load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sevensins-cosmetics.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                KeyBinding.Category.create(Identifier.of(SevenSinsCosmetics.MOD_ID, "main"))));

        // Hat renderer on every player model (own player, other players, ghost copies).
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer) {
                helper.register(new HatFeatureRenderer((net.minecraft.client.render.entity.feature.FeatureRendererContext) renderer));
            }
        });

        // Server -> client
        ClientPlayNetworking.registerGlobalReceiver(Payloads.LoadoutS2C.ID, (payload, ctx) ->
                ctx.client().execute(() -> ClientLoadouts.apply(payload.player(), payload.hat(), payload.anim())));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.DeathFxS2C.ID, (payload, ctx) -> {
            KillAnim a = KillAnim.byId(payload.anim());
            if (a == null) return;
            ctx.client().execute(() -> ClientFx.play(a, payload.victim(), payload.x(), payload.y(), payload.z(), payload.yaw()));
        });

        // Tell the server what we have equipped as soon as we join.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ClientLoadouts.clear();
            ClientConfig cfg = ClientConfig.get();
            if (client.player != null) ClientLoadouts.apply(client.player.getUuid(), cfg.hat, cfg.anim);
            ClientLoadouts.sendToServer();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientFx.clear();
            ClientLoadouts.clear();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new CosmeticsScreen());
                }
            }
            ClientFx.tick();
        });

        // Cinematic screen vignette / flash used by Black Hole (only while an animation asks for it).
        HudRenderCallback.EVENT.register((ctx, tick) -> {
            float v = ClientFx.overlayStrength();
            if (v <= 0.01f) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
            int rgb = ClientFx.overlayWhite() ? 0xE9D5FF : 0x1A0033;
            int edge = Math.round(Math.min(1f, v) * 150);
            int band = Math.max(8, h / 5);
            int col = edge << 24 | rgb;
            ctx.fillGradient(0, 0, w, band, col, rgb);
            ctx.fillGradient(0, h - band, w, h, rgb, col);
            ctx.fillGradient(0, 0, band, h, col, rgb);
            ctx.fillGradient(w - band, 0, w, h, rgb, col);
            if (ClientFx.overlayWhite()) ctx.fill(0, 0, w, h, Math.round(Math.min(1f, v) * 110) << 24 | rgb);
        });
    }
}
