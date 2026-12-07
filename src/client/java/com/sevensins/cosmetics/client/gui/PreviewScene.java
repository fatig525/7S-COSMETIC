package com.sevensins.cosmetics.client.gui;

import com.sevensins.cosmetics.client.Ease;
import com.sevensins.cosmetics.client.Sfx;
import com.sevensins.cosmetics.data.KillAnim;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * In-GUI preview of the three kill/death animations. It follows the same timeline as the world
 * versions (OctopusFx / BlackHoleFx / CrystalFx) but is drawn with 2D primitives around the real
 * 3D player model. Everything is stateless and allocation-free: particles are derived from a hash
 * of their index, so the cost is bounded by the quality setting.
 */
public final class PreviewScene {
    private PreviewScene() {}

    /** Where the 3D model should be drawn this frame (offsets are in blocks). */
    public static final class Body {
        public float dx, dy, scale = 1f, yawAdd;
        public boolean visible = true, clipAtFloor;

        void reset() {
            dx = dy = yawAdd = 0f;
            scale = 1f;
            visible = true;
            clipAtFloor = false;
        }
    }

    private static final int DEEP = 0x3A0F7A, PURPLE = 0x9B30FF, NEON = 0xD58BFF, VOID = 0x120022;
    private static final int PINK = 0xFF5EE0, VIOLET = 0x8B3DFF, LIGHT = 0xF0DBFF;

    static float h(int n) {
        n *= 0x9E3779B1;
        n ^= n >>> 15;
        n *= 0x85EBCA6B;
        n ^= n >>> 13;
        return (n & 0xFFFFFF) / (float) 0x1000000;
    }

    private static final float BH_X = -1.05f, BH_Y = 1.9f;   // black hole centre, blocks from floor centre

    /** Compute the model offset for time t (0..1). */
    public static void body(KillAnim a, float t, Body out) {
        out.reset();
        switch (a) {
            case OCTOPUS -> {
                float lift = Ease.outCubic(Ease.range(t, 0.40f, 0.56f));
                float pull = Ease.inCubic(Ease.range(t, 0.56f, 0.80f));
                out.dy = lift * 0.6f - pull * 2.4f;
                out.yawAdd = lift * 200f + pull * 520f;
                out.visible = t < 0.80f;
                out.clipAtFloor = pull > 0.01f;
            }
            case BLACK_HOLE -> {
                float lift = Ease.outCubic(Ease.range(t, 0.22f, 0.40f));
                float pull = Ease.inCubic(Ease.range(t, 0.40f, 0.66f));
                out.dx = Ease.lerp(0f, BH_X, pull);
                out.dy = Ease.lerp(lift * 0.5f, BH_Y - 0.8f, pull);
                out.scale = 1f - 0.75f * pull;
                out.yawAdd = lift * 90f + pull * 900f;
                out.visible = t < 0.66f;
            }
            case CRYSTAL -> {
                float shake = Ease.range(t, 0.66f, 0.80f);
                out.dx = (h((int) (t * 900f)) - 0.5f) * 0.06f * shake;
                out.visible = t < 0.80f;
            }
        }
    }

    // ------------------------------------------------------------------------------------------

    public static void back(DrawContext c, int x, int y, int w, int hgt, KillAnim a, float t, float alpha, float q, float time) {
        float cx = x + w / 2f, fy = y + hgt * 0.82f, ppb = hgt * 0.30f;
        switch (a) {
            case OCTOPUS -> {
                float open = Ease.outCubic(Ease.range(t, 0f, 0.14f));
                float close = Ease.inOutCubic(Ease.range(t, 0.80f, 0.92f));
                float r = ppb * 1.05f * open * (1f - close);
                if (r > 1f) {
                    Glass.ellipse(c, cx, fy, r * 1.15f, r * 0.42f, Glass.argb(PURPLE, 0.25f * alpha));
                    Glass.ellipse(c, cx, fy, r, r * 0.36f, Glass.argb(DEEP, 0.9f * alpha));
                    Glass.ellipse(c, cx, fy, r * 0.68f, r * 0.24f, Glass.argb(VOID, 0.95f * alpha));
                    Glass.ring(c, cx, fy, r, r * 0.36f, Glass.argb(NEON, 0.95f * alpha), 1, 48);
                    int n = Math.round(16 * q);
                    for (int i = 0; i < n; i++) {
                        double ang = h(i) * 6.2832 + time * 2.4 * (1.0 - h(i + 40) * 0.5);
                        float rr = r * (0.2f + 0.8f * h(i + 9));
                        dot(c, cx + (float) Math.cos(ang) * rr, fy + (float) Math.sin(ang) * rr * 0.36f, 2,
                                Glass.argb(h(i + 3) > 0.5f ? NEON : PURPLE, 0.9f * alpha));
                    }
                }
            }
            case BLACK_HOLE -> {
                float appear = Ease.outBack(Ease.range(t, 0f, 0.16f));
                float shrink = Ease.inOutCubic(Ease.range(t, 0.70f, 0.88f));
                float R = Math.max(0f, ppb * 0.55f * appear * (1f - shrink));
                float bx = cx + BH_X * ppb, by = fy - BH_Y * ppb;
                if (R > 1f) {
                    Glass.ellipse(c, bx, by, R * 2.3f, R * 0.95f, Glass.argb(VIOLET, 0.14f * alpha));
                    Glass.ellipse(c, bx, by, R * 1.1f, R * 1.1f, Glass.argb(PINK, 0.35f * alpha));
                    Glass.ellipse(c, bx, by, R, R, Glass.argb(VOID, 1f * alpha));
                    int n = Math.round(30 * q);
                    for (int i = 0; i < n; i++) {
                        double ang = h(i) * 6.2832 + time * 3.0;
                        float rr = R * (1.0f + 1.5f * h(i + 99));
                        dot(c, bx + (float) Math.cos(ang) * rr, by + (float) Math.sin(ang) * rr * 0.35f, 2,
                                Glass.argb(rr < R * 1.6f ? PINK : (h(i + 5) > .5f ? NEON : VIOLET), 0.95f * alpha));
                    }
                }
                if (t > 0.06f && t < 0.78f) {
                    int n = Math.round(18 * q);
                    for (int i = 0; i < n; i++) {
                        float ph = (time * 0.55f + h(i)) % 1f;
                        float rr = (1f - ph) * ppb * 2.4f;
                        double ang = h(i + 7) * 6.2832 + ph * 4.0;
                        dot(c, bx + (float) Math.cos(ang) * rr, by + (float) Math.sin(ang) * rr * 0.75f, 1,
                                Glass.argb(NEON, Math.min(1f, ph * 2f) * 0.9f * alpha));
                    }
                }
            }
            case CRYSTAL -> {
                float crack = Ease.outCubic(Ease.range(t, 0f, 0.14f));
                if (t < 0.84f && crack > 0.01f) {
                    for (int i = 0; i < 8; i++) {
                        int px = Math.round(cx), py = Math.round(fy);
                        for (int s = 1; s <= 10; s++) {
                            float u = s / 10f;
                            if (u > crack) break;
                            double ang = i * 0.7854 + Math.sin(u * 5 + i) * 0.18;
                            int nx = Math.round(cx + (float) Math.cos(ang) * u * ppb * 1.25f);
                            int ny = Math.round(fy + (float) Math.sin(ang) * u * ppb * 0.45f);
                            Glass.line(c, px, py, nx, ny, Glass.argb(u > .7f ? LIGHT : NEON, 0.95f * alpha), 1);
                            px = nx;
                            py = ny;
                        }
                    }
                }
            }
        }
    }

    public static void front(DrawContext c, int x, int y, int w, int hgt, KillAnim a, float t, float alpha, float q, float time) {
        float cx = x + w / 2f, fy = y + hgt * 0.82f, ppb = hgt * 0.30f;
        switch (a) {
            case OCTOPUS -> tentacles(c, cx, fy, ppb, t, alpha, q, time);
            case BLACK_HOLE -> {
                float f1 = t >= 0.66f && t < 0.76f ? 1f - Ease.range(t, 0.66f, 0.76f) : 0f;
                float f2 = t >= 0.88f && t < 0.97f ? 1f - Ease.range(t, 0.88f, 0.97f) : 0f;
                float f = Math.max(f1, f2);
                if (f > 0.01f) c.fill(x, y, x + w, y + hgt, Glass.argb(0xE9D5FF, 0.55f * f * alpha));
                if (t >= 0.88f && t < 0.95f) burst(c, cx + BH_X * ppb, fy - BH_Y * ppb, ppb, (t - 0.88f) / 0.07f, alpha, q);
            }
            case CRYSTAL -> crystals(c, cx, fy, ppb, t, alpha, q, time);
        }
    }

    private static void dot(DrawContext c, float x, float y, int s, int argb) {
        int ix = Math.round(x), iy = Math.round(y);
        c.fill(ix, iy, ix + s, iy + s, argb);
    }

    private static void burst(DrawContext c, float bx, float by, float ppb, float u, float alpha, float q) {
        int n = Math.round(46 * q);
        for (int i = 0; i < n; i++) {
            double ang = h(i) * 6.2832;
            float sp = ppb * (0.4f + 2.4f * h(i + 31)) * Ease.outCubic(u);
            dot(c, bx + (float) Math.cos(ang) * sp, by + (float) Math.sin(ang) * sp * 0.8f, 2,
                    Glass.argb(h(i + 2) > .5f ? PINK : NEON, (1f - u) * alpha));
        }
    }

    private static void tentacles(DrawContext c, float cx, float fy, float ppb, float t, float alpha, float q, float time) {
        if (t >= 0.88f) return;
        float close = Ease.inOutCubic(Ease.range(t, 0.80f, 0.92f));
        float grow = Ease.outCubic(Ease.range(t, 0.10f, 0.34f));
        float wrap = Ease.inOutCubic(Ease.range(t, 0.28f, 0.45f));
        float lift = Ease.outCubic(Ease.range(t, 0.40f, 0.56f));
        float pull = Ease.inCubic(Ease.range(t, 0.56f, 0.80f));
        float bodyY = lift * 0.6f - pull * 2.4f;
        float attach = Math.max(0.1f, bodyY + 0.9f);
        int steps = Math.max(8, Math.round(16 * q));
        for (int i = 0; i < 6; i++) {
            float base = i * 1.0472f + 0.4f;
            float phase = time * 3.2f + i * 1.7f;
            for (int s = 0; s <= steps; s++) {
                float u = (float) s / steps;
                if (u > grow) break;
                float hFree = u * 2.5f;
                float rFree = (1.0f * (1f - 0.45f * u) + (float) Math.sin(phase + u * 6f) * 0.2f * (1f - wrap)) * (1f - close * 0.5f);
                float aFree = base + (float) Math.sin(phase * 0.6f + u * 3f) * 0.5f;
                float hW = u * (attach + 0.6f);
                float rW = 0.5f + 0.08f * (float) Math.sin(u * 14 + phase);
                float aW = base + u * 7.5f + time * 1.3f;
                float hh = Ease.lerp(hFree, hW, wrap), rr = Ease.lerp(rFree, rW, wrap), aa = Ease.lerp(aFree, aW, wrap);
                float px = cx + (float) Math.cos(aa) * rr * ppb;
                float py = fy - hh * ppb + (float) Math.sin(aa) * rr * ppb * 0.25f;
                int sz = u < 0.35f ? 4 : (u < 0.7f ? 3 : 2);
                int col = (s & 1) == 0 ? DEEP : PURPLE;
                dot(c, px - sz / 2f, py - sz / 2f, sz, Glass.argb(col, 0.95f * alpha));
                if ((s & 3) == 0) dot(c, px, py, 1, Glass.argb(NEON, alpha));
            }
        }
    }

    private static void crystals(DrawContext c, float cx, float fy, float ppb, float t, float alpha, float q, float time) {
        float grow = Ease.outBack(Ease.range(t, 0.10f, 0.40f));
        float wrap = Ease.inOutCubic(Ease.range(t, 0.38f, 0.64f));
        if (t < 0.80f) {
            if (grow > 0.01f) {
                for (int i = 0; i < 10; i++) {
                    float ang = i * 0.6283f + h(i) * 0.3f;
                    float rad = 0.8f + h(i + 20) * 0.6f;
                    float hgt = (1.0f + h(i + 40) * 1.3f) * Math.min(1f, grow);
                    float bx = cx + (float) Math.cos(ang) * rad * ppb;
                    float by = fy + (float) Math.sin(ang) * rad * ppb * 0.4f;
                    float tipX = bx - (float) Math.cos(ang) * 0.3f * ppb, tipY = by - hgt * ppb;
                    int wd = 4;
                    for (int k = -wd; k <= wd; k += 2) {
                        Glass.line(c, Math.round(bx + k), Math.round(by), Math.round(tipX), Math.round(tipY),
                                Glass.argb(k == 0 ? LIGHT : (h(i + k + 9) > .5f ? VIOLET : NEON), 0.85f * alpha), 1);
                    }
                }
            }
            if (wrap > 0.01f) {
                float top = fy - 1.95f * ppb * wrap;
                int l = Math.round(cx - 0.55f * ppb), r = Math.round(cx + 0.55f * ppb);
                c.fillGradient(l, Math.round(top), r, Math.round(fy), Glass.argb(LIGHT, 0.45f * alpha), Glass.argb(VIOLET, 0.55f * alpha));
                Glass.line(c, l, Math.round(top), l, Math.round(fy), Glass.argb(LIGHT, alpha), 1);
                Glass.line(c, r, Math.round(top), r, Math.round(fy), Glass.argb(LIGHT, alpha), 1);
                Glass.line(c, l, Math.round(top), r, Math.round(top), Glass.argb(LIGHT, alpha), 1);
                Glass.line(c, Math.round(cx - 0.15f * ppb), Math.round(top), Math.round(cx + 0.3f * ppb), Math.round(fy), Glass.argb(LIGHT, 0.6f * alpha), 1);
            }
        } else {
            float u = Ease.range(t, 0.80f, 1.0f);
            int n = Math.round(56 * q);
            for (int i = 0; i < n; i++) {
                double ang = h(i) * 6.2832;
                float sp = ppb * (0.5f + 2.0f * h(i + 17)) * Ease.outCubic(u);
                float px = cx + (float) Math.cos(ang) * sp;
                float py = fy - ppb * (0.3f + 1.6f * h(i + 5)) + (float) Math.sin(ang) * sp * 0.25f + u * u * ppb * 1.4f;
                int col = h(i + 77) > .66f ? LIGHT : (h(i + 77) > .33f ? NEON : VIOLET);
                dot(c, px, py, h(i + 3) > .6f ? 3 : 2, Glass.argb(col, (1f - u) * alpha));
            }
        }
    }

    // ---- sound cues (same cues as the world animation, played once as t crosses them) -------

    private record Cue(float at, SoundEvent s, float vol, float pitch) {}

    private static final Cue[] OCT = {
            new Cue(0.00f, SoundEvents.BLOCK_PORTAL_TRIGGER, 0.9f, 0.55f),
            new Cue(0.12f, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 0.5f, 0.7f),
            new Cue(0.40f, SoundEvents.BLOCK_RESPAWN_ANCHOR_AMBIENT, 1.0f, 0.6f),
            new Cue(0.58f, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.5f),
            new Cue(0.82f, SoundEvents.BLOCK_PORTAL_TRAVEL, 0.35f, 1.5f)};
    private static final Cue[] BH = {
            new Cue(0.00f, SoundEvents.BLOCK_BEACON_ACTIVATE, 0.9f, 0.5f),
            new Cue(0.10f, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 0.5f, 0.6f),
            new Cue(0.40f, SoundEvents.BLOCK_END_PORTAL_SPAWN, 0.5f, 1.4f),
            new Cue(0.88f, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.8f, 0.7f)};
    private static final Cue[] CRY = {
            new Cue(0.00f, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0f, 0.6f),
            new Cue(0.12f, SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 1.0f, 0.8f),
            new Cue(0.40f, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.7f),
            new Cue(0.66f, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0f, 1.6f),
            new Cue(0.80f, SoundEvents.BLOCK_GLASS_BREAK, 1.0f, 0.7f)};

    /** Play every cue with prevT <= at < t. Positions are the listener's, so it is heard in the GUI. */
    public static void cues(KillAnim a, float prevT, float t, double x, double y, double z) {
        Cue[] list = switch (a) {
            case OCTOPUS -> OCT;
            case BLACK_HOLE -> BH;
            case CRYSTAL -> CRY;
        };
        for (Cue cue : list) {
            if (cue.at >= prevT && cue.at < t) Sfx.at(cue.s, x, y, z, cue.vol, cue.pitch);
        }
    }
}
