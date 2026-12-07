package com.sevensins.cosmetics.client.fx;

import com.sevensins.cosmetics.client.Ease;
import com.sevensins.cosmetics.data.KillAnim;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityPose;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;

import java.util.UUID;

/**
 * ANIMATION 01 - Giant Octopus (Abyssal Pull).
 * Portal opens under the victim, tentacles rise (particle chains with sine motion), wrap the body,
 * lift it, then drag it down through the portal, which closes in a flash.
 */
public class OctopusFx extends FxInstance {
    private static final int PURPLE = 0x9B30FF;
    private static final int DEEP = 0x3A0F7A;
    private static final int NEON = 0xD58BFF;

    private static final int TENTACLES = 6;
    private static final float PORTAL_R = 1.9f;

    public OctopusFx(UUID victim, ClientWorld world, double x, double y, double z, float yaw) {
        super(KillAnim.OCTOPUS, victim, world, x, y, z, yaw);
    }

    @Override
    protected void update(float t) {
        float time = elapsed;

        // Timeline segments.
        float open = Ease.outCubic(Ease.range(t, 0.00f, 0.14f));          // portal opens
        float close = Ease.inOutCubic(Ease.range(t, 0.80f, 0.92f));       // portal closes
        float portalR = PORTAL_R * open * (1f - close);
        float grow = Ease.outCubic(Ease.range(t, 0.10f, 0.34f));          // tentacles rise
        float wrap = Ease.inOutCubic(Ease.range(t, 0.28f, 0.45f));        // tentacles wrap the body
        float lift = Ease.outCubic(Ease.range(t, 0.40f, 0.56f));          // body lifted
        float pull = Ease.inCubic(Ease.range(t, 0.56f, 0.80f));           // dragged into the portal

        double bodyY = oy + lift * 1.3 - pull * 3.6;
        float spin = yaw + (lift * 200f) + pull * 520f;
        boolean holding = t < 0.80f;

        if (holding) {
            ghostAt(ox, bodyY, oz, spin, pull > 0.2f ? EntityPose.SWIMMING : EntityPose.STANDING);
        } else {
            removeGhost();
        }

        // ---- sound cues ----
        cue(0, t, 0.00f, SoundEvents.BLOCK_PORTAL_TRIGGER, ox, oy, oz, 0.9f, 0.55f);
        cue(1, t, 0.12f, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, ox, oy, oz, 0.7f, 0.7f);
        cue(2, t, 0.40f, SoundEvents.BLOCK_RESPAWN_ANCHOR_AMBIENT, ox, oy, oz, 1.0f, 0.6f);
        cue(3, t, 0.58f, SoundEvents.ENTITY_ENDERMAN_TELEPORT, ox, oy, oz, 1.0f, 0.5f);
        cue(4, t, 0.82f, SoundEvents.BLOCK_PORTAL_TRAVEL, ox, oy, oz, 0.45f, 1.5f);

        if (!visual) return;

        // ---- portal: swirling rings + distortion ----
        if (portalR > 0.05f) {
            int pts = n(34);
            for (int i = 0; i < pts; i++) {
                double a = rng.nextDouble() * Math.PI * 2 + time * 2.4;
                double r = portalR * (0.15 + 0.85 * Math.sqrt(rng.nextDouble()));
                double px = ox + Math.cos(a) * r, pz = oz + Math.sin(a) * r;
                dust(px, oy + 0.06, pz, r > portalR * 0.8 ? NEON : (rng.nextBoolean() ? PURPLE : DEEP), 1.1f);
            }
            // Space distortion: reverse-portal motes spiralling inward.
            int swirl = n(6);
            for (int i = 0; i < swirl; i++) {
                double a = rng.nextDouble() * Math.PI * 2;
                double r = portalR * (0.6 + 0.6 * rng.nextDouble());
                part(ParticleTypes.REVERSE_PORTAL, ox + Math.cos(a) * r, oy + 0.1, oz + Math.sin(a) * r,
                        -Math.cos(a) * 0.15, 0.04, -Math.sin(a) * 0.15);
            }
        }

        // ---- dark purple atmosphere ----
        if (t < 0.92f) {
            int fog = n(3);
            for (int i = 0; i < fog; i++) {
                dust(ox + (rng.nextDouble() - 0.5) * 6, oy + rng.nextDouble() * 3, oz + (rng.nextDouble() - 0.5) * 6,
                        DEEP, 2.0f);
            }
        }

        // ---- tentacles ----
        if (grow > 0.01f && t < 0.88f) {
            double attachY = Math.max(0.0, bodyY - oy + 1.0);       // where the tentacles grip the body
            int steps = Math.max(8, n(18));
            for (int i = 0; i < TENTACLES; i++) {
                double baseAng = i * (Math.PI * 2 / TENTACLES) + 0.4;
                double baseR = 1.5 * (1 - close * 0.5);
                double phase = time * 3.2 + i * 1.7;

                double lastX = 0, lastY = 0, lastZ = 0;
                for (int s = 0; s <= steps; s++) {
                    double u = (double) s / steps;
                    if (u > grow) break;

                    // Free-waving shape.
                    double heightFree = u * 3.6;
                    double radFree = baseR * (1.0 - 0.45 * u) + Math.sin(phase + u * 6.0) * 0.28 * (1 - wrap);
                    double angFree = baseAng + Math.sin(phase * 0.6 + u * 3.0) * 0.5;

                    // Wrapped shape: spiral around the body while following it up/down.
                    double heightWrap = u * Math.max(0.1, attachY + 0.8);
                    double radWrap = 0.62 + 0.12 * Math.sin(u * 14 + phase);
                    double angWrap = baseAng + u * 7.5 + time * 1.3;

                    double hgt = Ease.lerp((float) heightFree, (float) heightWrap, wrap);
                    double rad = Ease.lerp((float) radFree, (float) radWrap, wrap);
                    double ang = Ease.lerp((float) angFree, (float) angWrap, wrap);

                    double px = ox + Math.cos(ang) * rad;
                    double py = oy + hgt;
                    double pz = oz + Math.sin(ang) * rad;

                    float thick = (float) (1.7 - 0.9 * u);
                    dust(px, py, pz, (s & 1) == 0 ? DEEP : PURPLE, thick);
                    if ((s & 3) == 0) dust(px + 0.08, py, pz - 0.08, NEON, 0.6f);   // suckers
                    lastX = px;
                    lastY = py;
                    lastZ = pz;
                }
                if (grow > 0.2f && rng.nextInt(2) == 0) {
                    part(ParticleTypes.PORTAL, lastX, lastY, lastZ, 0, 0.05, 0);
                }
            }
        }

        // ---- energy rising off the portal & closing flash ----
        int energy = n(4);
        for (int i = 0; i < energy && portalR > 0.1f; i++) {
            double a = rng.nextDouble() * Math.PI * 2, r = rng.nextDouble() * portalR;
            part(ParticleTypes.END_ROD, ox + Math.cos(a) * r, oy + 0.1, oz + Math.sin(a) * r,
                    0, 0.06 + rng.nextDouble() * 0.05, 0);
        }
        if (t > 0.80f && t < 0.94f) {
            int burst = n(14);
            for (int i = 0; i < burst; i++) {
                double a = rng.nextDouble() * Math.PI * 2;
                part(ParticleTypes.END_ROD, ox, oy + 0.1, oz, Math.cos(a) * 0.25, 0.12 + rng.nextDouble() * 0.2, Math.sin(a) * 0.25);
            }
        }
        // ---- slow fading particles ----
        if (t >= 0.92f) {
            int left = Math.round(n(10) * (1f - t) * 10f);
            for (int i = 0; i < left; i++) {
                dust(ox + (rng.nextDouble() - 0.5) * 3, oy + rng.nextDouble() * 2.2, oz + (rng.nextDouble() - 0.5) * 3,
                        rng.nextBoolean() ? PURPLE : NEON, 0.8f);
            }
        }
    }
}
