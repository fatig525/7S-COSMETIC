package com.sevensins.cosmetics.client.fx;

import com.sevensins.cosmetics.client.Ease;
import com.sevensins.cosmetics.data.KillAnim;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityPose;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;

import java.util.UUID;

/**
 * ANIMATION 03 - Purple Crystal (Crystal Execution).
 * Energy cracks spread on the ground, crystals grow around the victim, a crystal shell wraps the body,
 * the statue shakes and shatters into amethyst shards that fade into glowing motes.
 */
public class CrystalFx extends FxInstance {
    private static final int VIOLET = 0x8B3DFF;
    private static final int NEON = 0xD58BFF;
    private static final int LIGHT = 0xF0DBFF;

    private static final int CRACKS = 8;
    private static final int SPIKES = 12;

    private final float[] spikeAngle = new float[SPIKES];
    private final float[] spikeRadius = new float[SPIKES];
    private final float[] spikeHeight = new float[SPIKES];
    private final float[] spikeLean = new float[SPIKES];
    private final float[] crackBend = new float[CRACKS];

    private boolean shattered;

    public CrystalFx(UUID victim, ClientWorld world, double x, double y, double z, float yaw) {
        super(KillAnim.CRYSTAL, victim, world, x, y, z, yaw);
        for (int i = 0; i < SPIKES; i++) {
            spikeAngle[i] = (float) (i * Math.PI * 2 / SPIKES + rng.nextFloat() * 0.3f);
            spikeRadius[i] = 0.85f + rng.nextFloat() * 0.7f;
            spikeHeight[i] = 1.1f + rng.nextFloat() * 1.5f;
            spikeLean[i] = 0.25f + rng.nextFloat() * 0.35f;
        }
        for (int i = 0; i < CRACKS; i++) crackBend[i] = (rng.nextFloat() - 0.5f) * 1.2f;
    }

    @Override
    protected void update(float t) {
        float crack = Ease.outCubic(Ease.range(t, 0.00f, 0.14f));
        float grow = Ease.outBack(Ease.range(t, 0.10f, 0.40f));
        float wrap = Ease.inOutCubic(Ease.range(t, 0.38f, 0.64f));
        float shake = Ease.range(t, 0.66f, 0.80f);

        // The victim stands still, trembling just before the shatter.
        if (t < 0.80f) {
            double jx = shake > 0 ? (rng.nextDouble() - 0.5) * 0.06 * shake : 0;
            double jz = shake > 0 ? (rng.nextDouble() - 0.5) * 0.06 * shake : 0;
            ghostAt(ox + jx, oy, oz + jz, yaw + (shake > 0 ? (rng.nextFloat() - 0.5f) * 6f * shake : 0f), EntityPose.STANDING);
        } else {
            removeGhost();
        }

        // ---- sound ----
        cue(0, t, 0.00f, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, ox, oy, oz, 1.0f, 0.6f);
        cue(1, t, 0.12f, SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, ox, oy, oz, 1.0f, 0.8f);
        cue(2, t, 0.40f, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, ox, oy, oz, 1.0f, 0.7f);
        cue(3, t, 0.66f, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, ox, oy, oz, 1.0f, 1.6f);
        cue(4, t, 0.80f, SoundEvents.BLOCK_GLASS_BREAK, ox, oy, oz, 1.0f, 0.7f);
        cue(5, t, 0.80f, SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, ox, oy, oz, 1.0f, 0.6f);

        if (!visual) return;

        // ---- energy cracks on the ground ----
        if (crack > 0.01f && t < 0.84f) {
            int steps = Math.max(6, n(12));
            for (int i = 0; i < CRACKS; i++) {
                double baseA = i * Math.PI * 2 / CRACKS;
                for (int s = 1; s <= steps; s++) {
                    double u = (double) s / steps;
                    if (u > crack) break;
                    double a = baseA + Math.sin(u * 5 + i) * 0.18 + crackBend[i] * u * 0.4;
                    double r = u * 2.4;
                    dust(ox + Math.cos(a) * r, oy + 0.05, oz + Math.sin(a) * r, u > 0.7 ? LIGHT : NEON, 0.9f);
                }
            }
        }

        // ---- crystals growing from the ground ----
        if (grow > 0.01f && t < 0.80f) {
            int pts = Math.max(6, n(14));
            for (int i = 0; i < SPIKES; i++) {
                double h = spikeHeight[i] * Math.min(1.0, grow);
                double lean = spikeLean[i];
                for (int s = 0; s <= pts; s++) {
                    double u = (double) s / pts;
                    double y = h * u;
                    double r = spikeRadius[i] - lean * u;
                    double width = (1.0 - u) * 0.20;
                    double a = spikeAngle[i];
                    double px = ox + Math.cos(a) * r, pz = oz + Math.sin(a) * r;
                    dust(px, oy + y, pz, u > 0.8 ? LIGHT : (rng.nextBoolean() ? VIOLET : NEON), 1.0f);
                    if (width > 0.05) {
                        dust(px + Math.cos(a + 1.57) * width, oy + y, pz + Math.sin(a + 1.57) * width, VIOLET, 0.8f);
                        dust(px - Math.cos(a + 1.57) * width, oy + y, pz - Math.sin(a + 1.57) * width, VIOLET, 0.8f);
                    }
                }
                if (rng.nextInt(6) == 0) {
                    part(ParticleTypes.END_ROD, ox + Math.cos(spikeAngle[i]) * spikeRadius[i], oy + h, oz + Math.sin(spikeAngle[i]) * spikeRadius[i], 0, 0.04, 0);
                }
            }
        }

        // ---- crystal shell wrapping the body (hexagonal prism of particles) ----
        if (wrap > 0.01f && t < 0.80f) {
            double height = 1.95 * wrap;
            int rows = Math.max(5, n(10));
            for (int row = 0; row <= rows; row++) {
                double y = height * row / rows;
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3 + y * 0.9;
                    double a2 = (k + 1) * Math.PI / 3 + y * 0.9;
                    double r = 0.62 - 0.07 * Math.abs(y - 1.0);
                    double mx = (Math.cos(a) + Math.cos(a2)) * 0.5 * r, mz = (Math.sin(a) + Math.sin(a2)) * 0.5 * r;
                    dust(ox + Math.cos(a) * r, oy + y, oz + Math.sin(a) * r, VIOLET, 1.1f);
                    dust(ox + mx, oy + y, oz + mz, rng.nextBoolean() ? NEON : LIGHT, 0.9f);
                }
            }
            // Neon lighting pulse.
            if (rng.nextInt(2) == 0) {
                part(ParticleTypes.END_ROD, ox + (rng.nextDouble() - 0.5), oy + rng.nextDouble() * height, oz + (rng.nextDouble() - 0.5), 0, 0.02, 0);
            }
        }

        // ---- shatter ----
        if (t >= 0.80f && !shattered) {
            shattered = true;
            BlockStateParticleEffect shard = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.getDefaultState());
            BlockStateParticleEffect glass = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.PURPLE_STAINED_GLASS.getDefaultState());
            int count = n(160);
            for (int i = 0; i < count; i++) {
                double a = rng.nextDouble() * Math.PI * 2;
                double sp = 0.15 + rng.nextDouble() * 0.45;
                double y = oy + rng.nextDouble() * 2.0;
                part(i % 3 == 0 ? glass : shard, ox + Math.cos(a) * 0.5, y, oz + Math.sin(a) * 0.5,
                        Math.cos(a) * sp, (rng.nextDouble() - 0.2) * 0.4, Math.sin(a) * sp);
            }
            int motes = n(80);
            for (int i = 0; i < motes; i++) {
                double a = rng.nextDouble() * Math.PI * 2, sp = rng.nextDouble() * 0.35;
                part(ParticleTypes.END_ROD, ox, oy + 0.3 + rng.nextDouble() * 1.6, oz,
                        Math.cos(a) * sp, rng.nextDouble() * 0.2, Math.sin(a) * sp);
                dust(ox + Math.cos(a) * sp * 3, oy + 0.3 + rng.nextDouble() * 1.6, oz + Math.sin(a) * sp * 3,
                        rng.nextBoolean() ? NEON : LIGHT, 1.0f);
            }
        }

        // ---- shards fade into glowing particles ----
        if (t >= 0.84f) {
            int left = Math.round(n(10) * (1f - t) * 8f);
            for (int i = 0; i < left; i++) {
                part(ParticleTypes.END_ROD, ox + (rng.nextDouble() - 0.5) * 2.4, oy + rng.nextDouble() * 2.2, oz + (rng.nextDouble() - 0.5) * 2.4,
                        0, 0.03 + rng.nextDouble() * 0.04, 0);
            }
        }
    }
}
