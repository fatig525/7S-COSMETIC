package com.sevensins.cosmetics.client.render;

import com.sevensins.cosmetics.data.Hat;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Procedural geometry for every hat, as lists of coloured boxes in "head space" pixels.
 * Head space: x right, y DOWN (head spans y -8..0), z forward = negative (face at z = -4).
 * 1 unit = 1/16 block.
 */
public final class HatShapes {
    private HatShapes() {}

    public static final int GROUP_STATIC = 0;
    public static final int GROUP_ORBIT = 1;

    public record Box(float x0, float y0, float z0, float x1, float y1, float z1,
                      int argb, boolean emissive, int group) {}

    private static final Map<Hat, List<Box>> CACHE = new EnumMap<>(Hat.class);

    public static List<Box> of(Hat hat) {
        return CACHE.computeIfAbsent(hat, HatShapes::build);
    }

    // ---- builders -------------------------------------------------------------------------

    private static final class B {
        final List<Box> out = new ArrayList<>();
        final int primary, accent;

        B(Hat h) {
            primary = h.primary;
            accent = h.accent;
        }

        B box(float x0, float y0, float z0, float x1, float y1, float z1, int c, boolean glow) {
            out.add(new Box(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1),
                    Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1), c, glow, GROUP_STATIC));
            return this;
        }

        B orbit(float x0, float y0, float z0, float x1, float y1, float z1, int c) {
            out.add(new Box(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1),
                    Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1), c, true, GROUP_ORBIT));
            return this;
        }

        /** Same box mirrored across the x = 0 plane. */
        B pair(float x0, float y0, float z0, float x1, float y1, float z1, int c, boolean glow) {
            box(x0, y0, z0, x1, y1, z1, c, glow);
            return box(-x0, y0, z0, -x1, y1, z1, c, glow);
        }

        /** Square ring (hollow) with outer half-size h and wall thickness t. */
        B ring(float yTop, float yBot, float h, float t, int c, boolean glow) {
            box(-h, yTop, -h, h, yBot, -h + t, c, glow);
            box(-h, yTop, h - t, h, yBot, h, c, glow);
            box(-h, yTop, -h + t, -h + t, yBot, h - t, c, glow);
            return box(h - t, yTop, -h + t, h, yBot, h - t, c, glow);
        }
    }

    private static List<Box> build(Hat hat) {
        B b = new B(hat);
        int P = hat.primary, A = hat.accent;
        switch (hat) {
            case ROYAL_CROWN, DARK_CROWN -> {
                b.ring(-10.3f, -8.2f, 4.5f, 0.8f, P, false);
                float tip = hat == Hat.DARK_CROWN ? -13.4f : -12.4f;
                for (float x : new float[]{-3.7f, 3.7f}) {
                    for (float z : new float[]{-3.7f, 3.7f}) b.box(x - 0.5f, tip, z - 0.5f, x + 0.5f, -10.3f, z + 0.5f, P, false);
                }
                b.box(-0.6f, tip - 0.6f, -4.2f, 0.6f, -10.3f, -3.0f, P, false);
                b.box(-0.9f, tip - 1.4f, -4.5f, 0.9f, tip - 0.4f, -3.2f, A, true);
                b.box(-0.7f, -9.8f, -4.75f, 0.7f, -8.7f, -4.5f, A, true);
            }
            case PURPLE_CAP -> {
                b.box(-4.5f, -10.2f, -4.5f, 4.5f, -8.2f, 4.5f, P, false);
                b.box(-3.6f, -11.0f, -3.6f, 3.6f, -10.2f, 3.6f, P, false);
                b.box(-4.5f, -8.7f, -8.4f, 4.5f, -8.2f, -4.5f, A == 0 ? P : 0xFF3A1A80, false);
                b.box(-0.5f, -11.6f, -0.5f, 0.5f, -11.0f, 0.5f, A, true);
            }
            case GAMING_HEADPHONES, NEON_HEADPHONES -> {
                boolean neon = hat == Hat.NEON_HEADPHONES;
                b.box(-5.2f, -9.6f, -0.6f, 5.2f, -8.8f, 0.6f, P, false);
                b.pair(-5.2f, -9.6f, -0.6f, -4.6f, -5.5f, 0.6f, P, false);
                b.pair(-6.4f, -6.0f, -1.9f, -4.6f, -1.8f, 1.9f, P, false);
                b.pair(-6.7f, -5.2f, -1.2f, -6.4f, -2.6f, 1.2f, A, true);
                if (neon) b.box(-4.8f, -9.9f, -0.3f, 4.8f, -9.6f, 0.3f, A, true);
            }
            case BLACK_SUNGLASSES, PURPLE_SUNGLASSES -> {
                b.pair(-3.7f, -5.2f, -4.75f, -0.5f, -3.2f, -4.3f, P, false);
                b.box(-0.5f, -4.8f, -4.7f, 0.5f, -4.2f, -4.3f, A, false);
                b.pair(-4.5f, -4.9f, -4.7f, -4.15f, -4.3f, 0.0f, A, false);
                if (hat == Hat.PURPLE_SUNGLASSES) b.pair(-3.3f, -4.9f, -4.8f, -0.9f, -3.5f, -4.74f, A, true);
            }
            case CAT_EARS -> {
                b.box(-4.5f, -8.7f, -0.6f, 4.5f, -8.1f, 0.6f, P, false);
                b.pair(-4.4f, -9.8f, -0.6f, -2.0f, -8.4f, 0.6f, P, false);
                b.pair(-3.9f, -11.0f, -0.6f, -2.6f, -9.8f, 0.6f, P, false);
                b.pair(-3.7f, -10.0f, -0.75f, -2.7f, -8.8f, -0.6f, A, true);
            }
            case DEVIL_HORNS -> {
                b.pair(-3.7f, -9.6f, -1.2f, -2.3f, -8.2f, 0.2f, P, false);
                b.pair(-4.0f, -10.8f, -1.1f, -2.8f, -9.6f, 0.1f, P, false);
                b.pair(-4.4f, -11.9f, -1.0f, -3.5f, -10.8f, -0.1f, A, false);
            }
            case ANGEL_HALO -> {
                float h = 3.8f;
                b.box(-h, -14.2f, -h, h, -13.5f, -h + 0.7f, P, true);
                b.box(-h, -14.2f, h - 0.7f, h, -13.5f, h, P, true);
                b.box(-h, -14.2f, -h + 0.7f, -h + 0.7f, -13.5f, h - 0.7f, P, true);
                b.box(h - 0.7f, -14.2f, -h + 0.7f, h, -13.5f, h - 0.7f, P, true);
            }
            case DRAGON_HORNS -> {
                b.pair(-3.4f, -9.8f, -1.6f, -1.8f, -8.2f, 0.4f, P, false);
                b.pair(-4.2f, -11.6f, -2.0f, -2.9f, -9.8f, -0.1f, P, false);
                b.pair(-5.2f, -13.2f, -2.7f, -4.0f, -11.6f, -1.3f, P, false);
                b.pair(-5.8f, -14.4f, -3.2f, -5.0f, -13.2f, -2.3f, A, true);
            }
            case CYBER_HELMET -> {
                b.box(-4.7f, -9.2f, -4.7f, 4.7f, -6.6f, 4.7f, P, false);
                b.pair(-4.7f, -6.6f, -4.7f, -4.3f, -1.0f, 4.7f, P, false);
                b.box(-4.7f, -6.6f, 4.3f, 4.7f, -1.0f, 4.7f, P, false);
                b.box(-4.85f, -7.4f, -4.85f, 4.85f, -6.7f, -4.5f, A, true);
                b.box(3.2f, -11.6f, -0.4f, 3.9f, -9.2f, 0.4f, P, false);
                b.box(3.0f, -12.4f, -0.6f, 4.1f, -11.6f, 0.6f, A, true);
            }
            case GALAXY_CROWN -> {
                b.ring(-10.3f, -8.2f, 4.5f, 0.8f, P, false);
                for (float x : new float[]{-3.7f, 0f, 3.7f}) {
                    b.box(x - 0.5f, -12.8f, -4.2f, x + 0.5f, -10.3f, -3.2f, P, false);
                    b.box(x - 0.5f, -12.8f, 3.2f, x + 0.5f, -10.3f, 4.2f, P, false);
                    b.box(x - 0.7f, -13.8f, -4.4f, x + 0.7f, -12.8f, -3.0f, A, true);
                }
                b.box(-4.2f, -9.8f, -4.75f, 4.2f, -8.8f, -4.5f, A, true);
                for (int i = 0; i < 4; i++) {
                    double ang = i * Math.PI / 2.0;
                    float cx = (float) Math.cos(ang) * 7.2f, cz = (float) Math.sin(ang) * 7.2f;
                    float cy = -12.5f + (i % 2 == 0 ? 0f : 1.6f);
                    b.orbit(cx - 0.6f, cy - 0.6f, cz - 0.6f, cx + 0.6f, cy + 0.6f, cz + 0.6f, i % 2 == 0 ? A : 0xFFFFFFFF);
                }
            }
            case SEVENSINS_EXCLUSIVE -> {
                b.box(-4.6f, -12.2f, -4.6f, 4.6f, -8.2f, 4.6f, P, false);
                for (float x : new float[]{-4.2f, 4.2f}) {
                    for (float z : new float[]{-4.2f, 4.2f}) b.box(x - 0.5f, -13.2f, z - 0.5f, x + 0.5f, -12.2f, z + 0.5f, A, true);
                }
                float z0 = -4.95f, z1 = -4.65f;
                b.box(-2.4f, -11.5f, z0, 2.4f, -10.6f, z1, A, true);
                b.box(0.9f, -10.6f, z0, 2.4f, -9.8f, z1, A, true);
                b.box(0.1f, -9.8f, z0, 1.6f, -9.0f, z1, A, true);
                b.box(-0.7f, -9.0f, z0, 0.8f, -8.5f, z1, A, true);
            }
        }
        return List.copyOf(b.out);
    }
}
