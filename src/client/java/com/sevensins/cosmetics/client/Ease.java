package com.sevensins.cosmetics.client;

/** Tiny easing / math helpers. All inputs are clamped to [0,1] where it matters. */
public final class Ease {
    private Ease() {}

    public static float clamp01(float t) {
        return t < 0f ? 0f : Math.min(t, 1f);
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float outCubic(float t) {
        t = clamp01(t);
        float u = 1f - t;
        return 1f - u * u * u;
    }

    public static float inCubic(float t) {
        t = clamp01(t);
        return t * t * t;
    }

    public static float inOutCubic(float t) {
        t = clamp01(t);
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    public static float outBack(float t) {
        t = clamp01(t);
        float c1 = 1.70158f, c3 = c1 + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    /** Remap t from [a,b] to [0,1], clamped. */
    public static float range(float t, float a, float b) {
        return clamp01((t - a) / (b - a));
    }

    /** Frame-rate independent exponential smoothing toward a target. */
    public static float damp(float current, float target, float speed, float dt) {
        return current + (target - current) * (1f - (float) Math.exp(-speed * dt));
    }
}
