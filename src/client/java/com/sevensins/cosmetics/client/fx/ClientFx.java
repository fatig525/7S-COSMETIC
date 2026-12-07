package com.sevensins.cosmetics.client.fx;

import com.sevensins.cosmetics.data.KillAnim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Owns every running world animation. Ticked once per client tick; idle cost is an empty-list check. */
public final class ClientFx {
    private ClientFx() {}

    private static final int MAX_ACTIVE = 6;
    private static final List<FxInstance> ACTIVE = new ArrayList<>();

    public static void play(KillAnim anim, UUID victim, double x, double y, double z, float yaw) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;
        if (world == null) return;
        if (ACTIVE.size() >= MAX_ACTIVE) ACTIVE.remove(0).end();
        // A player can only have one animation at a time.
        ACTIVE.removeIf(f -> {
            if (f.victim.equals(victim)) {
                f.end();
                return true;
            }
            return false;
        });
        FxInstance fx = switch (anim) {
            case OCTOPUS -> new OctopusFx(victim, world, x, y, z, yaw);
            case BLACK_HOLE -> new BlackHoleFx(victim, world, x, y, z, yaw);
            case CRYSTAL -> new CrystalFx(victim, world, x, y, z, yaw);
        };
        ACTIVE.add(fx);
    }

    public static void tick() {
        if (ACTIVE.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.isPaused()) return;
        ACTIVE.removeIf(fx -> !fx.tick());
    }

    /** Remove everything (disconnect / world change). */
    public static void clear() {
        for (FxInstance f : ACTIVE) f.end();
        ACTIVE.clear();
    }

    /** True while the vanilla corpse of a victim must not be drawn (the ghost replaces it). */
    public static boolean isCorpseHidden(Entity e) {
        if (ACTIVE.isEmpty()) return false;
        if (!(e instanceof PlayerEntity p) || e instanceof GhostPlayerEntity) return false;
        if (!p.isDead()) return false;
        for (FxInstance f : ACTIVE) if (f.victim.equals(p.getUuid())) return true;
        return false;
    }

    /** Strongest overlay among running animations for the local screen. */
    public static float overlayStrength() {
        float v = 0f;
        for (FxInstance f : ACTIVE) v = Math.max(v, f.overlayStrength());
        return v;
    }

    public static boolean overlayWhite() {
        for (FxInstance f : ACTIVE) if (f.overlayStrength() > 0.01f && f.overlayWhite()) return true;
        return false;
    }

    public static boolean isActive() {
        return !ACTIVE.isEmpty();
    }
}
