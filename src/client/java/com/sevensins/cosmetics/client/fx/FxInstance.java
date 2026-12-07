package com.sevensins.cosmetics.client.fx;

import com.mojang.authlib.GameProfile;
import com.sevensins.cosmetics.client.ClientConfig;
import com.sevensins.cosmetics.client.Sfx;
import com.sevensins.cosmetics.data.KillAnim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.sound.SoundEvent;

import java.util.Random;
import java.util.UUID;

/**
 * One running kill/death animation in the world. Subclasses describe the timeline in
 * normalised time (0..1); this class handles ghost body, timing, sound cues and particle budget.
 */
public abstract class FxInstance {
    protected static final double TICK_DT = 0.05;

    public final KillAnim anim;
    public final UUID victim;
    protected final ClientWorld world;
    protected final double ox, oy, oz;
    protected final float yaw;
    protected final float duration;           // seconds
    protected final boolean sound;
    protected final boolean visual;
    protected final float q;                  // particle scale
    protected final Random rng = new Random();

    protected GhostPlayerEntity ghost;
    protected float elapsed;                  // seconds
    private int soundMask;
    private boolean finished;

    private static int nextGhostId = 1_500_000_000;

    protected FxInstance(KillAnim anim, UUID victim, ClientWorld world, double x, double y, double z, float yaw) {
        this.anim = anim;
        this.victim = victim;
        this.world = world;
        this.ox = x;
        this.oy = y;
        this.oz = z;
        this.yaw = yaw;
        ClientConfig.AnimSettings s = ClientConfig.get().settingsFor(anim);
        this.duration = anim.baseDuration * Math.max(0.5f, Math.min(1.5f, s.duration));
        this.sound = s.sound;
        this.visual = s.visual;
        this.q = ClientConfig.get().particleScale();
        spawnGhost();
    }

    private void spawnGhost() {
        PlayerEntity v = world.getPlayerByUuid(victim);
        SkinTextures skin = null;
        String name = "Player";
        if (v != null) {
            name = v.getGameProfile().name();
            if (v instanceof AbstractClientPlayerEntity a) skin = a.getSkinTextures();
        }
        ghost = new GhostPlayerEntity(world, new GameProfile(UUID.randomUUID(), name), victim, skin);
        ghost.setId(nextGhostId++);
        if (v != null) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ghost.equipStack(slot, v.getEquippedStack(slot).copy());
            }
        }
        ghost.refreshPositionAndAngles(ox, oy, oz, yaw, 0f);
        world.addEntity(ghost);
    }

    /** Advance one client tick. Returns false when the animation is over and can be removed. */
    public final boolean tick() {
        if (finished) return false;
        elapsed += (float) TICK_DT;
        float t = Math.min(1f, elapsed / duration);
        update(t);
        if (t >= 1f) {
            end();
            return false;
        }
        return true;
    }

    protected abstract void update(float t);

    /** Normalised 0..1 progress for HUD / overlay effects. */
    public float progress() {
        return Math.min(1f, elapsed / duration);
    }

    /** Overlay strength (0..1) for the local player's screen, 0 by default. */
    public float overlayStrength() {
        return 0f;
    }

    public boolean overlayWhite() {
        return false;
    }

    public final void end() {
        if (finished) return;
        finished = true;
        removeGhost();
    }

    protected void removeGhost() {
        if (ghost != null) {
            ghost.discard();
            ghost = null;
        }
    }

    // ---- helpers -----------------------------------------------------------------------------

    /** Fire a sound exactly once, when t first passes {@code at}. */
    protected void cue(int index, float t, float at, SoundEvent s, double x, double y, double z, float vol, float pitch) {
        if (!sound || t < at || (soundMask & (1 << index)) != 0) return;
        soundMask |= 1 << index;
        Sfx.at(s, x, y, z, vol, pitch);
    }

    protected int n(int base) {
        return Math.max(1, Math.round(base * q));
    }

    protected void dust(double x, double y, double z, int rgb, float size) {
        if (!visual) return;
        world.addParticleClient(new DustParticleEffect(rgb, size), x, y, z, 0, 0, 0);
    }

    protected void part(ParticleEffect p, double x, double y, double z, double vx, double vy, double vz) {
        if (!visual) return;
        world.addParticleClient(p, x, y, z, vx, vy, vz);
    }

    protected void ghostAt(double x, double y, double z, float yawDeg, EntityPose pose) {
        if (ghost == null) return;
        ghost.setGhostPose(pose);
        ghost.moveTo(x, y, z, yawDeg);
    }

    /** Forward unit vector (x,z) of the victim. */
    protected double fx() { return -Math.sin(Math.toRadians(yaw)); }

    protected double fz() { return Math.cos(Math.toRadians(yaw)); }

    protected static boolean localViewerNear(double x, double y, double z, double range) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && mc.player.squaredDistanceTo(x, y, z) < range * range;
    }
}
