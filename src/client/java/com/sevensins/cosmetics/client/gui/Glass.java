package com.sevensins.cosmetics.client.gui;

import net.minecraft.client.gui.DrawContext;

/**
 * Cheap 2D "liquid glass" primitives built only from DrawContext fills (no custom shaders),
 * so they cost a few dozen quads per panel.
 */
public final class Glass {
    private Glass() {}

    // Palette
    public static final int DEEP_PURPLE = 0x2A0F5C;
    public static final int DARK_VIOLET = 0x14072E;
    public static final int BLACK = 0x07030F;
    public static final int NEON = 0xB45CFF;
    public static final int NEON_HI = 0xD9A8FF;
    public static final int LAVENDER = 0xC9B6FF;
    public static final int WHITE = 0xFFFFFF;

    public static int argb(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return a << 24 | (rgb & 0xFFFFFF);
    }

    public static int mix(int rgbA, int rgbB, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round((rgbA >> 16 & 0xFF) * (1 - t) + (rgbB >> 16 & 0xFF) * t);
        int g = Math.round((rgbA >> 8 & 0xFF) * (1 - t) + (rgbB >> 8 & 0xFF) * t);
        int b = Math.round((rgbA & 0xFF) * (1 - t) + (rgbB & 0xFF) * t);
        return r << 16 | g << 8 | b;
    }

    /** Horizontal inset of a rounded corner for a row {@code i} (0 = outermost) of radius r. */
    private static int inset(int r, int i) {
        double dy = r - i - 0.5;
        return (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /** Solid rounded rectangle (ARGB). */
    public static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int argb) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            c.fill(x + in, y + i, x + w - in, y + i + 1, argb);
            c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, argb);
        }
        c.fill(x, y + r, x + w, y + h - r, argb);
    }

    /** Rounded rectangle with a vertical gradient between two ARGB colours. */
    public static void roundGradient(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            c.fill(x + in, y + i, x + w - in, y + i + 1, lerpArgb(top, bottom, (i + 0.5f) / h));
            c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, lerpArgb(top, bottom, (h - 1 - i + 0.5f) / h));
        }
        c.fillGradient(x, y + r, x + w, y + h - r, lerpArgb(top, bottom, (float) r / h), lerpArgb(top, bottom, (float) (h - r) / h));
    }

    /** 1px rounded outline. */
    public static void roundBorder(DrawContext c, int x, int y, int w, int h, int r, int argb) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            int nextIn = i + 1 < r ? inset(r, i + 1) : 0;
            // Top & bottom edges + the small steps that connect to the next row.
            if (i == 0) {
                c.fill(x + in, y, x + w - in, y + 1, argb);
                c.fill(x + in, y + h - 1, x + w - in, y + h, argb);
            } else {
                c.fill(x + in, y + i, x + Math.min(in + (inset(r, i - 1) - in) + 1, w / 2), y + i + 1, argb);
                c.fill(x + w - Math.min(in + (inset(r, i - 1) - in) + 1, w / 2), y + i, x + w - in, y + i + 1, argb);
                c.fill(x + in, y + h - 1 - i, x + Math.min(in + (inset(r, i - 1) - in) + 1, w / 2), y + h - i, argb);
                c.fill(x + w - Math.min(in + (inset(r, i - 1) - in) + 1, w / 2), y + h - 1 - i, x + w - in, y + h - i, argb);
            }
        }
        c.fill(x, y + r, x + 1, y + h - r, argb);
        c.fill(x + w - 1, y + r, x + w, y + h - r, argb);
    }

    /** Soft outer glow built from a few expanding translucent borders. */
    public static void glow(DrawContext c, int x, int y, int w, int h, int r, int rgb, float strength, int spread) {
        for (int i = spread; i >= 1; i--) {
            float a = strength * (1f - (float) i / (spread + 1)) * 0.35f;
            roundBorder(c, x - i, y - i, w + i * 2, h + i * 2, r + i, argb(rgb, a));
        }
    }

    /**
     * Full liquid-glass panel: translucent gradient body, inner highlight on top, soft violet bottom,
     * neon border, and optional ambient glow.
     */
    public static void panel(DrawContext c, int x, int y, int w, int h, int r, float alpha, float glowStrength) {
        if (alpha <= 0.01f) return;
        if (glowStrength > 0f) glow(c, x, y, w, h, r, NEON, glowStrength * alpha, 4);
        roundGradient(c, x, y, w, h, r, argb(0x3B1A7A, 0.62f * alpha), argb(BLACK, 0.74f * alpha));
        // Glass highlight: bright sliver along the top and a faint sheen over the upper third.
        c.fill(x + r, y + 1, x + w - r, y + 2, argb(WHITE, 0.22f * alpha));
        c.fillGradient(x + 2, y + 2, x + w - 2, y + Math.max(3, h / 3), argb(WHITE, 0.07f * alpha), argb(WHITE, 0f));
        // Soft violet pool at the bottom.
        c.fillGradient(x + 2, y + h - Math.max(3, h / 4), x + w - 2, y + h - 2, argb(NEON, 0f), argb(NEON, 0.10f * alpha));
        roundBorder(c, x, y, w, h, r, argb(NEON, 0.55f * alpha));
    }

    /** Smaller inset glass tile (cells, buttons). {@code selected} 0..1 drives neon border + fill. */
    public static void tile(DrawContext c, int x, int y, int w, int h, int r, float alpha, float hover, float selected) {
        if (alpha <= 0.01f) return;
        float lit = Math.max(hover * 0.6f, selected);
        if (lit > 0.01f) glow(c, x, y, w, h, r, NEON, lit * alpha, 3);
        int topC = mix(0x2A1560, 0x6A35D0, lit);
        int botC = mix(0x120828, 0x3A1A90, lit);
        roundGradient(c, x, y, w, h, r, argb(topC, (0.55f + 0.25f * lit) * alpha), argb(botC, (0.70f + 0.15f * lit) * alpha));
        c.fill(x + r, y + 1, x + w - r, y + 2, argb(WHITE, (0.10f + 0.22f * lit) * alpha));
        roundBorder(c, x, y, w, h, r, argb(mix(0x6A3FD0, NEON_HI, lit), (0.35f + 0.65f * lit) * alpha));
    }

    private static int lerpArgb(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = Math.round((a >>> 24) * (1 - t) + (b >>> 24) * t);
        int rgb = mix(a & 0xFFFFFF, b & 0xFFFFFF, t);
        return aa << 24 | rgb;
    }

    /** Filled ellipse via horizontal scanlines. */
    public static void ellipse(DrawContext c, float cx, float cy, float rx, float ry, int argb) {
        int iy = (int) Math.ceil(ry);
        for (int dy = -iy; dy <= iy; dy++) {
            float f = dy / ry;
            if (Math.abs(f) > 1f) continue;
            float half = (float) (rx * Math.sqrt(1 - f * f));
            c.fill(Math.round(cx - half), Math.round(cy + dy), Math.round(cx + half), Math.round(cy + dy) + 1, argb);
        }
    }

    /** Elliptical ring (outline) from points, thickness in px. */
    public static void ring(DrawContext c, float cx, float cy, float rx, float ry, int argb, int thick, int segments) {
        for (int i = 0; i < segments; i++) {
            double a = i * Math.PI * 2 / segments;
            int px = Math.round(cx + (float) Math.cos(a) * rx);
            int py = Math.round(cy + (float) Math.sin(a) * ry);
            c.fill(px, py, px + thick, py + thick, argb);
        }
    }

    public static void line(DrawContext c, int x0, int y0, int x1, int y1, int argb, int thick) {
        int dx = x1 - x0, dy = y1 - y0;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            c.fill(x0, y0, x0 + thick, y0 + thick, argb);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int px = x0 + dx * i / steps, py = y0 + dy * i / steps;
            c.fill(px, py, px + thick, py + thick, argb);
        }
    }
}
