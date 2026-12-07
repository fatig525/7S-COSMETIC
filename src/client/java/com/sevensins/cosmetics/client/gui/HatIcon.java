package com.sevensins.cosmetics.client.gui;

import com.sevensins.cosmetics.client.render.HatShapes;
import com.sevensins.cosmetics.data.Hat;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Front-view 2D icon of a hat, built from the same boxes the 3D renderer uses (so they always match). */
public final class HatIcon {
    private HatIcon() {}

    private static final Map<Hat, List<HatShapes.Box>> SORTED = new EnumMap<>(Hat.class);

    private static List<HatShapes.Box> sorted(Hat hat) {
        return SORTED.computeIfAbsent(hat, h -> {
            List<HatShapes.Box> l = new ArrayList<>(HatShapes.of(h));
            // Far boxes first (larger z = further from the viewer who looks at the face).
            l.sort(Comparator.comparingDouble((HatShapes.Box b) -> -b.z1()));
            return l;
        });
    }

    /** Draws centred on (cx, cy); {@code px} is the size of one head-space unit in GUI pixels. */
    public static void draw(DrawContext c, Hat hat, float cx, float cy, float px, float alpha) {
        // Head-space y runs from about -15 (top of tall hats) to -1 (headphone cups): centre at -8.
        for (HatShapes.Box b : sorted(hat)) {
            int x0 = Math.round(cx + b.x0() * px), x1 = Math.round(cx + b.x1() * px);
            int y0 = Math.round(cy + (b.y0() + 8f) * px), y1 = Math.round(cy + (b.y1() + 8f) * px);
            if (x1 <= x0) x1 = x0 + 1;
            if (y1 <= y0) y1 = y0 + 1;
            int col = b.argb();
            float a = ((col >>> 24) / 255f) * alpha;
            c.fill(x0, y0, x1, y1, Glass.argb(col, a));
            if (b.emissive()) {
                // Subtle bloom around glowing parts.
                c.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, Glass.argb(col, 0.12f * alpha));
            }
        }
    }
}
