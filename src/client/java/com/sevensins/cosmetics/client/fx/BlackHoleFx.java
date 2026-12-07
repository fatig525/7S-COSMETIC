package com.sevensins.cosmetics.client.fx;

import com.sevensins.cosmetics.client.Ease;
import com.sevensins.cosmetics.data.KillAnim;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityPose;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;

import java.util.UUID;

/**
 * ANIMATION 02 - Black Hole (Void Consumption).
 * A purple black hole opens behind the victim, particles spiral in, the body is lifted and
 * pulled into the core, the hole collapses and ends in a cosmic explosion. The local player's
 * screen gets a vignette / flash while nearby (cinematic effect).
 */
public class BlackHoleFx extends FxInstance {
    private static final int VIOLET = 0x7A2CFF;
    private static final int NEON = 0xC77DFF;
    private static final int PINK = 0xFF5EE0;
    private static final int VOID = 0x120022;

    private final double cx, cy, cz;       // black hole centre
    private float overlay;
    private boolean white;

    public BlackHoleFx(UUID victim, ClientWorld world, double x, double y, double z, float yaw) {
        super(KillAnim.BLACK_HOLE, victim, world, x, y, z, yaw);
        // Behind the character.
        this.cx = x - fx() * 3.2;
        this.cy = y + 1.7;
        this.cz = z - fz() * 3.2;
    }

    @Override
    public float overlayStrength() {
        return overlay;
    }

    @Override
    public boolean overlayWhite() {
        return white;
    }

    @Override
    protected void update(float t) {
        float time = elapsed;

        float appear = Ease.outBack(Ease.range(t, 0.00f, 0.16f));
        float shrink = Ease.inOutCubic(Ease.range(t, 0.70f, 0.88f));
        float radius = Math.max(0f, 1.25f * appear * (1f - shrink));
        float lift = Ease.outCubic(Ease.range(t, 0.22f, 0.40f));
        float pull = Ease.inCubic(Ease.range(t, 0.40f, 0.66f));

        // Body path: stand -> lift -> pulled into the core.
        double bx = Ease.lerp((float) ox, (float) cx, pull);
        double by = Ease.lerp((float) (oy + lift * 1.1), (float) (cy - 1.0), pull);
        double bz = Ease.lerp((float) oz, (float) cz, pull);
        float spin = yaw + lift * 90f + pull * 900f;

        if (t < 0.66f) {
            ghostAt(bx, by, bz, spin, pull > 0.1f ? EntityPose.SWIMMING : EntityPose.STANDING);
        } else {
            removeGhost();
        }

        // Cinematic overlay for a nearby local player.
        boolean near = localViewerNear(cx, cy, cz, 20);
        float v = near ? Ease.range(t, 0.05f, 0.25f) * (1f - Ease.range(t, 0.78f, 0.9f)) * 0.55f : 0f;
        overlay = v;
        white = false;
        if (near && t >= 0.66f && t < 0.76f) {
            overlay = 0.8f * (1f - Ease.range(t, 0.66f, 0.76f));
            white = true;
        }
        if (near && t >= 0.88f && t < 0.97f) {
            overlay = 0.9f * (1f - Ease.range(t, 0.88f, 0.97f));
            white = true;
        }

        // ---- sound ----
        cue(0, t, 0.00f, SoundEvents.BLOCK_BEACON_ACTIVATE, cx, cy, cz, 0.9f, 0.5f);
        cue(1, t, 0.10f, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, cx, cy, cz, 0.6f, 0.6f);
        cue(2, t, 0.40f, SoundEvents.BLOCK_END_PORTAL_SPAWN, cx, cy, cz, 0.6f, 1.4f);
        cue(3, t, 0.66f, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, cx, cy, cz, 0.35f, 0.5f);
        cue(4, t, 0.88f, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, cx, cy, cz, 0.9f, 0.7f);

        if (!visual) return;

        // ---- the hole: dark core + accretion disk ----
        if (radius > 0.05f) {
            int core = n(22);
            for (int i = 0; i < core; i++) {
                double a = rng.nextDouble() * Math.PI * 2, b = Math.acos(2 * rng.nextDouble() - 1);
                double r = radius * 0.55 * Math.cbrt(rng.nextDouble());
                dust(cx + r * Math.sin(b) * Math.cos(a), cy + r * Math.cos(b), cz + r * Math.sin(b) * Math.sin(a), VOID, 2.2f);
            }
            int disk = n(40);
            double tilt = 0.5;
            for (int i = 0; i < disk; i++) {
                double a = rng.nextDouble() * Math.PI * 2 + time * 3.0;
                double r = radius * (0.9 + rng.nextDouble() * 1.5);
                double lx = Math.cos(a) * r, lz = Math.sin(a) * r;
                double ly = lz * Math.sin(tilt) + (rng.nextDouble() - 0.5) * 0.08;
                lz = lz * Math.cos(tilt);
                int col = r < radius * 1.5 ? PINK : (rng.nextBoolean() ? NEON : VIOLET);
                dust(cx + lx, cy + ly, cz + lz, col, 0.9f);
            }
            // Space distortion rings.
            int rings = n(10);
            for (int i = 0; i < rings; i++) {
                double a = rng.nextDouble() * Math.PI * 2, r = radius * (2.4 + rng.nextDouble());
                part(ParticleTypes.REVERSE_PORTAL, cx + Math.cos(a) * r, cy + (rng.nextDouble() - 0.5) * r * 0.6,
                        cz + Math.sin(a) * r, -Math.cos(a) * 0.18, 0, -Math.sin(a) * 0.18);
            }
        }

        // ---- gravitational field: galaxy particles get pulled to the centre ----
        if (t > 0.06f && t < 0.78f) {
            int pulled = n(16);
            for (int i = 0; i < pulled; i++) {
                double a = rng.nextDouble() * Math.PI * 2;
                double r = 3.0 + rng.nextDouble() * 4.5;
                double h = (rng.nextDouble() - 0.5) * 4.0;
                double px = cx + Math.cos(a) * r, py = cy + h, pz = cz + Math.sin(a) * r;
                double dx = cx - px, dy = cy - py, dz = cz - pz;
                double len = Math.max(0.001, Math.sqrt(dx * dx + dy * dy + dz * dz));
                double sp = 0.28;
                // Tangential swirl so the flow curves.
                part(rng.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.PORTAL,
                        px, py, pz, dx / len * sp - dz / len * 0.12, dy / len * sp, dz / len * sp + dx / len * 0.12);
            }
        }

        // ---- collapse + cosmic explosion ----
        if (t >= 0.88f && t < 0.93f) {
            int burst = n(70);
            for (int i = 0; i < burst; i++) {
                double a = rng.nextDouble() * Math.PI * 2, b = Math.acos(2 * rng.nextDouble() - 1);
                double sp = 0.25 + rng.nextDouble() * 0.5;
                double vx = Math.sin(b) * Math.cos(a) * sp, vy = Math.cos(b) * sp, vz = Math.sin(b) * Math.sin(a) * sp;
                part(rng.nextInt(2) == 0 ? ParticleTypes.END_ROD : ParticleTypes.FIREWORK, cx, cy, cz, vx, vy, vz);
                dust(cx + vx * 2, cy + vy * 2, cz + vz * 2, rng.nextBoolean() ? PINK : NEON, 1.4f);
            }
            if (cueOnce()) part(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 0, 0, 0);
        }
        // Lingering cosmic dust.
        if (t >= 0.93f) {
            int left = Math.round(n(8) * (1f - t) * 12f);
            for (int i = 0; i < left; i++) {
                dust(cx + (rng.nextDouble() - 0.5) * 6, cy + (rng.nextDouble() - 0.5) * 4, cz + (rng.nextDouble() - 0.5) * 6,
                        rng.nextBoolean() ? VIOLET : NEON, 0.7f);
            }
        }
    }

    private boolean exploded;

    private boolean cueOnce() {
        if (exploded) return false;
        exploded = true;
        return true;
    }
}
