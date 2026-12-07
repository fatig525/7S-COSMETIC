package com.sevensins.cosmetics.client.gui;

import com.sevensins.cosmetics.client.ClientConfig;
import com.sevensins.cosmetics.client.ClientLoadouts;
import com.sevensins.cosmetics.client.Ease;
import com.sevensins.cosmetics.client.Sfx;
import com.sevensins.cosmetics.data.Hat;
import com.sevensins.cosmetics.data.KillAnim;
import com.sevensins.cosmetics.data.Rarity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.text.Text;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/**
 * The 7Sins Cosmetics menu. All layout is in "local" units (588 x 290); the whole UI is then
 * fitted/scaled/translated onto the screen, which is what gives the scale-in + slide-in animation.
 * Two categories only: HAT and KILL DEATH.
 */
public class CosmeticsScreen extends Screen {
    // ---- layout (local units) ----
    private static final int MW = 430, MH = 290, GAP = 8, PW = 150;
    private static final int W = MW + GAP + PW, H = MH;
    private static final int PX = MW + GAP;                          // preview panel x
    private static final int LIST_X = 118, LIST_Y = 52, LIST_W = 300, LIST_H = 150;
    private static final int GRID_TOP = 76, GRID_BOTTOM = 200, CELL = 52, STEP = 58, COLS = 5;
    private static final int SC_X = PX + 4, SC_Y = 22, SC_W = PW - 8, SC_H = MH - 30; // 3D scene rect

    // ids for hover / press tracking
    private static final int B_CLOSE = 0, B_TAB_HAT = 1, B_TAB_KD = 2, B_EQUIP = 3, B_PREVIEW = 4, B_UISOUND = 5,
            B_QUALITY = 6, B_TGL_SOUND = 7, B_TGL_FX = 8, B_SLIDER = 9, B_CARD = 10, B_CELL = 20, ID_COUNT = 40;

    private static final String[] QUALITY = {"Low", "Medium", "High"};

    // ---- state ----
    private int tab, prevTab;
    private float tabAnim = 1f;
    private int tabDir = 1;
    private Hat selHat = Hat.ROYAL_CROWN;
    private KillAnim selAnim = KillAnim.OCTOPUS;
    private Hat shownHat;

    private float open, scroll, scrollTarget, rot = 20f, zoom = 1f, zoomTarget = 1f;
    private boolean closing, dragPreview, dragSlider;
    private float swap = 1f, equipFx = 1f;

    private boolean previewing;
    private float previewClock, previewLastT, previewHold;

    private long lastNs;
    private float time;
    private int hoverId = -1, lastHoverId = -1, pressedId = -1;
    private final float[] hov = new float[ID_COUNT], press = new float[ID_COUNT];
    private final float[] selV = new float[ID_COUNT];
    private final float[] tgl = new float[2];
    private final PreviewScene.Body body = new PreviewScene.Body();

    // current screen transform (local -> screen)
    private float cxs, cys, curS = 1f;

    public CosmeticsScreen() {
        super(Text.literal("7Sins Cosmetics"));
    }

    // ============================================================================================
    // lifecycle
    // ============================================================================================

    @Override
    protected void init() {
        ClientConfig cfg = ClientConfig.get();
        Hat eqH = Hat.byId(cfg.hat);
        KillAnim eqA = KillAnim.byId(cfg.anim);
        if (eqH != null) selHat = eqH;
        if (eqA != null) selAnim = eqA;
        shownHat = eqH != null ? eqH : null;
        if (tab == 0 && eqH == null) shownHat = null;
        ClientLoadouts.setPreview(true, shownHat);
        if (open <= 0f && !closing) Sfx.menuOpen();
        lastNs = System.nanoTime();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (closing) return;
        closing = true;
        stopPreview();
        Sfx.menuClose();
    }

    @Override
    public void removed() {
        ClientLoadouts.setPreview(false, null);
        super.removed();
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_M) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    // ============================================================================================
    // helpers
    // ============================================================================================

    private static boolean owned(String id) {
        // Local build: every cosmetic is unlocked. The Locked state below is fully wired, so an
        // economy / permission system only needs to change this one method.
        return true;
    }

    private int shownTab() {
        return tabAnim < 0.4f ? prevTab : tab;
    }

    private float contentAlpha() {
        return tabAnim < 0.4f ? 1f - tabAnim / 0.4f : (tabAnim - 0.4f) / 0.6f;
    }

    private float contentOffset() {
        return tabAnim < 0.4f ? -tabDir * 18f * Ease.outCubic(tabAnim / 0.4f)
                : tabDir * 18f * (1f - Ease.outCubic((tabAnim - 0.4f) / 0.6f));
    }

    private float lx(double mx) {
        return (float) ((mx - cxs) / curS + W / 2f);
    }

    private float ly(double my) {
        return (float) ((my - cys) / curS + H / 2f);
    }

    private float sx(float x) {
        return cxs + (x - W / 2f) * curS;
    }

    private float sy(float y) {
        return cys + (y - H / 2f) * curS;
    }

    private static boolean in(float px, float py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private float maxScroll() {
        int rows = (Hat.values().length + COLS - 1) / COLS;
        return Math.max(0f, rows * STEP - 6 - (GRID_BOTTOM - GRID_TOP));
    }

    private int hit(float x, float y) {
        if (in(x, y, MW - 34, 12, 22, 22)) return B_CLOSE;
        if (in(x, y, 12, 56, 96, 28)) return B_TAB_HAT;
        if (in(x, y, 12, 90, 96, 28)) return B_TAB_KD;
        if (in(x, y, 12, 148, 96, 22)) return B_UISOUND;
        if (in(x, y, 12, 176, 96, 22)) return B_QUALITY;
        boolean ready = tabAnim >= 0.6f;
        if (ready && in(x, y, MW - 132, tab == 0 ? 232 : 216, 110, tab == 0 ? 30 : 24)) return B_EQUIP;
        if (ready && tab == 1) {
            if (in(x, y, MW - 132, 246, 110, 24)) return B_PREVIEW;
            if (in(x, y, 56, 246, 36, 20)) return B_TGL_SOUND;
            if (in(x, y, 142, 246, 36, 20)) return B_TGL_FX;
            if (in(x, y, 188, 254, 108, 16)) return B_SLIDER;
        }
        if (ready && y >= GRID_TOP && y < GRID_BOTTOM && x >= LIST_X && x < LIST_X + LIST_W) {
            if (tab == 0) {
                for (int i = 0; i < Hat.values().length; i++) {
                    int cx = 126 + (i % COLS) * STEP, cy = Math.round(GRID_TOP + (i / COLS) * STEP - scroll);
                    if (in(x, y, cx, cy, CELL, CELL)) return B_CELL + i;
                }
            } else {
                for (int i = 0; i < KillAnim.values().length; i++) {
                    if (in(x, y, 126, GRID_TOP + i * 41, 284, 36)) return B_CARD + i;
                }
            }
        }
        return -1;
    }

    // ---- text ------------------------------------------------------------------------------

    private void text(DrawContext c, String s, float x, float y, int rgb, float a, float sc) {
        if (a < 0.05f) return;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(sc, sc);
        c.drawText(textRenderer, s, 0, 0, Glass.argb(rgb, a), false);
        c.getMatrices().popMatrix();
    }

    private void textC(DrawContext c, String s, float cx, float y, int rgb, float a, float sc) {
        text(c, s, cx - textRenderer.getWidth(s) * sc / 2f, y, rgb, a, sc);
    }

    // ---- widgets ---------------------------------------------------------------------------

    private void button(DrawContext c, int id, int x, int y, int w, int h, String label, float a, float primary, boolean enabled) {
        float hv = enabled ? hov[id] : 0f, pr = enabled ? press[id] : 0f;
        float sc = 1f + 0.04f * hv - 0.05f * pr;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x + w / 2f, y + h / 2f);
        c.getMatrices().scale(sc, sc);
        c.getMatrices().translate(-w / 2f, -h / 2f);
        Glass.tile(c, 0, 0, w, h, 8, a * (enabled ? 1f : 0.55f), hv, primary);
        textC(c, label, w / 2f, (h - 8) / 2f, enabled ? Glass.WHITE : Glass.LAVENDER, a, 1f);
        c.getMatrices().popMatrix();
    }

    private void toggle(DrawContext c, int id, int idx, int x, int y, String label, boolean on, float a) {
        text(c, label, x - 40, y + 3, Glass.LAVENDER, a, 0.9f);
        float k = tgl[idx];
        int bx = x + 0, by = y;
        Glass.roundRect(c, bx, by, 26, 12, 6, Glass.argb(Glass.mix(0x2A1560, 0x8A3DFF, k), 0.9f * a));
        Glass.roundBorder(c, bx, by, 26, 12, 6, Glass.argb(Glass.mix(0x6A3FD0, Glass.NEON_HI, Math.max(k, hov[id])), 0.9f * a));
        int kx = Math.round(bx + 2 + k * 14);
        Glass.roundRect(c, kx, by + 2, 8, 8, 4, Glass.argb(Glass.WHITE, 0.95f * a));
    }

    private void badge(DrawContext c, Rarity r, int x, int y, float a) {
        String s = r.label;
        int w = Math.round(textRenderer.getWidth(s) * 0.85f) + 12;
        Glass.roundRect(c, x, y, w, 13, 6, Glass.argb(r.color, 0.20f * a));
        Glass.roundBorder(c, x, y, w, 13, 6, Glass.argb(r.color, 0.8f * a));
        text(c, s, x + 6, y + 3, r.color, a, 0.85f);
    }

    private void checkMark(DrawContext c, float cx, float cy, float a) {
        Glass.ellipse(c, cx, cy, 6.5f, 6.5f, Glass.argb(Glass.NEON, 0.95f * a));
        Glass.line(c, Math.round(cx) - 3, Math.round(cy), Math.round(cx) - 1, Math.round(cy) + 2, Glass.argb(Glass.WHITE, a), 1);
        Glass.line(c, Math.round(cx) - 1, Math.round(cy) + 2, Math.round(cx) + 3, Math.round(cy) - 2, Glass.argb(Glass.WHITE, a), 1);
    }

    private void iconHat(DrawContext c, int x, int y, float a) {
        Glass.roundRect(c, x + 2, y + 2, 14, 8, 3, Glass.argb(Glass.WHITE, a));
        c.fill(x, y + 9, x + 18, y + 12, Glass.argb(Glass.WHITE, a));
    }

    private void iconSkull(DrawContext c, int x, int y, float a) {
        Glass.ellipse(c, x + 9, y + 6, 8, 6.5f, Glass.argb(Glass.WHITE, a));
        c.fill(x + 5, y + 10, x + 13, y + 14, Glass.argb(Glass.WHITE, a));
        c.fill(x + 4, y + 4, x + 8, y + 8, Glass.argb(Glass.DARK_VIOLET, a));
        c.fill(x + 10, y + 4, x + 14, y + 8, Glass.argb(Glass.DARK_VIOLET, a));
    }

    // ============================================================================================
    // render
    // ============================================================================================

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        super.renderBackground(c, mouseX, mouseY, delta);      // vanilla blur + dim (respects the user's blur setting)
        c.fill(0, 0, width, height, Glass.argb(0x07030F, 0.45f * Ease.outCubic(open)));
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNs) / 1_000_000_000f);
        lastNs = now;
        update(dt);

        float eased = Ease.outCubic(open);
        if (closing && open < 0.015f) {
            super.close();       // really leave the screen
            return;
        }

        float a = eased;
        float fit = Math.min(1f, Math.min((width - 12f) / W, (height - 12f) / H));
        curS = fit * (0.90f + 0.10f * eased);
        cxs = width / 2f;
        cys = height / 2f + (1f - eased) * 26f;

        float mlx = lx(mouseX), mly = ly(mouseY);
        hoverId = (open > 0.6f && !closing) ? hit(mlx, mly) : -1;
        if (hoverId != lastHoverId) {
            if (hoverId >= 0) Sfx.hover();
            lastHoverId = hoverId;
        }

        renderBackground(c, mouseX, mouseY, delta);

        // ---------------- 2D layer 1: panels, lists, scene background ----------------
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(cxs, cys);
        c.getMatrices().scale(curS, curS);
        c.getMatrices().translate(-W / 2f, -H / 2f);

        float pulse = 0.65f + 0.35f * (float) Math.sin(time * 1.6f);
        Glass.panel(c, 0, 0, MW, MH, 14, a, 0.55f * pulse);
        Glass.panel(c, PX, 0, PW, MH, 14, a, 0.55f * pulse);

        drawHeader(c, a);
        drawSidebar(c, a);
        drawContent(c, a);
        drawInfoBar(c, a);
        drawPreviewBack(c, a);

        c.getMatrices().popMatrix();

        // ---------------- 3D player model (real model, real skin, real hat renderer) ----------------
        if (open > 0.5f) drawModel(c, a);

        // ---------------- 2D layer 2: effects in front of the model ----------------
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(cxs, cys);
        c.getMatrices().scale(curS, curS);
        c.getMatrices().translate(-W / 2f, -H / 2f);
        drawPreviewFront(c, a);
        c.getMatrices().popMatrix();
    }

    private void update(float dt) {
        time += dt;
        open = Ease.damp(open, closing ? 0f : 1f, closing ? 14f : 11f, dt);
        if (!closing && open > 0.995f) open = 1f;
        scroll = Ease.damp(scroll, scrollTarget, 16f, dt);
        zoom = Ease.damp(zoom, zoomTarget, 14f, dt);
        if (tabAnim < 1f) tabAnim = Math.min(1f, tabAnim + dt / 0.38f);
        if (swap < 1f) swap = Math.min(1f, swap + dt / 0.40f);
        if (equipFx < 1f) equipFx = Math.min(1f, equipFx + dt / 0.75f);
        if (!dragPreview && !previewing) rot += 14f * dt;   // slow idle turntable

        for (int i = 0; i < ID_COUNT; i++) {
            hov[i] = Ease.damp(hov[i], i == hoverId ? 1f : 0f, 18f, dt);
            press[i] = Ease.damp(press[i], i == pressedId ? 1f : 0f, 28f, dt);
        }
        for (int i = 0; i < Hat.values().length; i++) {
            selV[B_CELL + i] = Ease.damp(selV[B_CELL + i], (tab == 0 && Hat.values()[i] == selHat) ? 1f : 0f, 14f, dt);
        }
        for (int i = 0; i < KillAnim.values().length; i++) {
            selV[B_CARD + i] = Ease.damp(selV[B_CARD + i], (tab == 1 && KillAnim.values()[i] == selAnim) ? 1f : 0f, 14f, dt);
        }
        ClientConfig.AnimSettings s = ClientConfig.get().settingsFor(selAnim);
        tgl[0] = Ease.damp(tgl[0], s.sound ? 1f : 0f, 18f, dt);
        tgl[1] = Ease.damp(tgl[1], s.visual ? 1f : 0f, 18f, dt);

        if (previewing) {
            float dur = selAnim.baseDuration * Math.max(0.5f, Math.min(1.5f, s.duration));
            previewClock += dt;
            float t = Math.min(1f, previewClock / dur);
            if (s.sound) {
                ClientPlayerEntity p = MinecraftClient.getInstance().player;
                if (p != null) PreviewScene.cues(selAnim, previewLastT, t >= 1f ? 1.01f : t, p.getX(), p.getY(), p.getZ());
            }
            previewLastT = t;
            if (t >= 1f) {
                previewHold += dt;
                if (previewHold > 0.7f) stopPreview();
            }
        }
    }

    private void stopPreview() {
        previewing = false;
        previewClock = 0f;
        previewLastT = 0f;
        previewHold = 0f;
    }

    private float previewT() {
        if (!previewing) return 0f;
        float dur = selAnim.baseDuration * Math.max(0.5f, Math.min(1.5f, ClientConfig.get().settingsFor(selAnim).duration));
        return Math.min(1f, previewClock / dur);
    }

    // ---- header ----------------------------------------------------------------------------

    private void drawHeader(DrawContext c, float a) {
        // Logo
        Glass.tile(c, 14, 10, 28, 28, 8, a, 0f, 0.9f);
        textC(c, "7", 28, 14, Glass.WHITE, a, 2.0f);
        text(c, "SINS", 18, 31, Glass.NEON_HI, a * 0.9f, 0.55f);
        // Title
        text(c, "COSMETICS", 52, 10, Glass.WHITE, a, 1.55f);
        text(c, "Customize Your Character", 52, 27, Glass.LAVENDER, a, 0.95f);
        // Divider
        c.fill(12, 46, MW - 12, 47, Glass.argb(Glass.NEON, 0.25f * a));
        // Close
        int x = MW - 34, y = 12;
        button(c, B_CLOSE, x, y, 22, 22, "", a, 0f, true);
        float hv = hov[B_CLOSE];
        int col = Glass.argb(Glass.WHITE, a);
        Glass.line(c, x + 7, y + 7, x + 15, y + 15, col, 2);
        Glass.line(c, x + 15, y + 7, x + 7, y + 15, col, 2);
        if (hv > 0.01f) Glass.glow(c, x, y, 22, 22, 8, Glass.NEON, hv * a, 2);
    }

    // ---- sidebar ---------------------------------------------------------------------------

    private void drawSidebar(DrawContext c, float a) {
        tabButton(c, B_TAB_HAT, 56, "Hat", tab == 0, a, true);
        tabButton(c, B_TAB_KD, 90, "Kill Death", tab == 1, a, false);

        c.fill(14, 134, 106, 135, Glass.argb(Glass.NEON, 0.2f * a));
        ClientConfig cfg = ClientConfig.get();
        button(c, B_UISOUND, 12, 148, 96, 22, "UI Sound: " + (cfg.uiSound ? "On" : "Off"), a, 0f, true);
        button(c, B_QUALITY, 12, 176, 96, 22, "FX: " + QUALITY[cfg.quality], a, 0f, true);
    }

    private void tabButton(DrawContext c, int id, int y, String label, boolean active, float a, boolean hatIcon) {
        float hv = hov[id], pr = press[id];
        float sc = 1f + 0.03f * hv - 0.04f * pr;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(12 + 48, y + 14);
        c.getMatrices().scale(sc, sc);
        c.getMatrices().translate(-48, -14);
        Glass.tile(c, 0, 0, 96, 28, 9, a, hv, active ? 1f : 0f);
        if (hatIcon) iconHat(c, 10, 8, a); else iconSkull(c, 10, 6, a);
        text(c, label, 34, 10, Glass.WHITE, a * (active ? 1f : 0.8f), 1f);
        c.getMatrices().popMatrix();
    }

    // ---- content (grid / cards) -----------------------------------------------------------

    private void drawContent(DrawContext c, float a) {
        Glass.panel(c, LIST_X, LIST_Y, LIST_W, LIST_H, 10, a * 0.8f, 0f);
        int dt = shownTab();
        float ca = contentAlpha() * a;
        float off = contentOffset();

        // header strip
        String title = dt == 0 ? "Hat" : "Kill Death";
        int count = dt == 0 ? Hat.values().length : KillAnim.values().length;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(off, 0);
        if (dt == 0) iconHat(c, LIST_X + 10, LIST_Y + 8, ca); else iconSkull(c, LIST_X + 10, LIST_Y + 6, ca);
        text(c, title, LIST_X + 34, LIST_Y + 9, Glass.WHITE, ca, 1.1f);
        String cnt = count + " items";
        text(c, cnt, LIST_X + LIST_W - 12 - textRenderer.getWidth(cnt) * 0.9f, LIST_Y + 10, Glass.NEON_HI, ca, 0.9f);
        c.fill(LIST_X + 8, LIST_Y + 21, LIST_X + LIST_W - 8, LIST_Y + 22, Glass.argb(Glass.NEON, 0.2f * ca));

        c.enableScissor(Math.round(sx(LIST_X + 2)), Math.round(sy(GRID_TOP - 2)), Math.round(sx(LIST_X + LIST_W - 2)), Math.round(sy(GRID_BOTTOM + 2)));
        if (dt == 0) drawHatGrid(c, ca); else drawAnimCards(c, ca);
        c.disableScissor();

        // scrollbar
        if (dt == 0 && maxScroll() > 0f) {
            float frac = scroll / maxScroll();
            int th = 26, ty = Math.round(GRID_TOP + frac * (GRID_BOTTOM - GRID_TOP - th));
            Glass.roundRect(c, LIST_X + LIST_W - 6, ty, 2, th, 1, Glass.argb(Glass.NEON, 0.6f * ca));
        }
        c.getMatrices().popMatrix();
    }

    private void drawHatGrid(DrawContext c, float a) {
        ClientConfig cfg = ClientConfig.get();
        Hat[] hats = Hat.values();
        for (int i = 0; i < hats.length; i++) {
            Hat h = hats[i];
            int x = 126 + (i % COLS) * STEP;
            int y = Math.round(GRID_TOP + (i / COLS) * STEP - scroll);
            if (y > GRID_BOTTOM || y + CELL < GRID_TOP) continue;
            int id = B_CELL + i;
            float hv = hov[id], sel = selV[id], pr = press[id];
            float sc = 1f + 0.05f * hv + 0.03f * sel - 0.06f * pr;
            boolean owned = owned(h.id);
            boolean eq = h.id.equals(cfg.hat);
            float rg = h.rarity.glowStrength() * (0.65f + 0.35f * (float) Math.sin(time * (1.2f + h.rarity.ordinal() * 0.4f) + i));

            c.getMatrices().pushMatrix();
            c.getMatrices().translate(x + CELL / 2f, y + CELL / 2f);
            c.getMatrices().scale(sc, sc);
            c.getMatrices().translate(-CELL / 2f, -CELL / 2f);

            Glass.tile(c, 0, 0, CELL, CELL, 8, a, hv, sel);
            // Rarity: coloured edge + glow strength + bottom accent.
            Glass.roundBorder(c, 0, 0, CELL, CELL, 8, Glass.argb(h.rarity.color, (0.25f + 0.55f * rg) * a));
            if (h.rarity.ordinal() >= 3) Glass.glow(c, 0, 0, CELL, CELL, 8, h.rarity.color & 0xFFFFFF, rg * a, 2);
            c.fill(10, CELL - 5, CELL - 10, CELL - 4, Glass.argb(h.rarity.color, 0.9f * a));
            // Shine sweep on Legendary / Mythic.
            if (h.rarity.ordinal() >= 4) {
                float sw = ((time * 26f + i * 13f) % 90f) - 20f;
                if (sw > 2 && sw < CELL - 4) c.fill(Math.round(sw), 3, Math.round(sw) + 2, CELL - 3, Glass.argb(Glass.WHITE, 0.10f * a));
            }
            HatIcon.draw(c, h, CELL / 2f, CELL / 2f - 3f, 1.85f, owned ? a : a * 0.35f);
            if (!owned) {
                Glass.roundRect(c, CELL / 2 - 6, CELL / 2 - 4, 12, 9, 2, Glass.argb(Glass.LAVENDER, a));
                Glass.roundBorder(c, CELL / 2 - 4, CELL / 2 - 9, 8, 7, 3, Glass.argb(Glass.LAVENDER, a));
            }
            if (eq) checkMark(c, CELL - 9, CELL - 11, a);
            c.getMatrices().popMatrix();
        }
    }

    private void drawAnimCards(DrawContext c, float a) {
        ClientConfig cfg = ClientConfig.get();
        KillAnim[] anims = KillAnim.values();
        for (int i = 0; i < anims.length; i++) {
            KillAnim k = anims[i];
            int id = B_CARD + i;
            int x = 126, y = GRID_TOP + i * 41, w = 284, h = 36;
            float hv = hov[id], sel = selV[id], pr = press[id];
            float sc = 1f + 0.015f * hv - 0.02f * pr;
            boolean eq = k.id.equals(cfg.anim);
            float rg = k.rarity.glowStrength() * (0.65f + 0.35f * (float) Math.sin(time * 1.5f + i));

            c.getMatrices().pushMatrix();
            c.getMatrices().translate(x + w / 2f, y + h / 2f);
            c.getMatrices().scale(sc, sc);
            c.getMatrices().translate(-w / 2f, -h / 2f);
            Glass.tile(c, 0, 0, w, h, 8, a, hv, sel);
            Glass.roundBorder(c, 0, 0, w, h, 8, Glass.argb(k.rarity.color, (0.25f + 0.5f * rg) * a));

            // Number chip
            Glass.roundRect(c, 8, 7, 22, 22, 6, Glass.argb(k.rarity.color, 0.18f * a));
            Glass.roundBorder(c, 8, 7, 22, 22, 6, Glass.argb(k.rarity.color, 0.8f * a));
            textC(c, "0" + (i + 1), 19, 14, k.rarity.color, a, 1f);

            text(c, k.displayName, 38, 6, Glass.WHITE, a, 1.05f);
            String d = k.description;
            text(c, textRenderer.trimToWidth(d, Math.round((w - 38 - 78) / 0.78f)), 38, 20, Glass.LAVENDER, a * 0.9f, 0.78f);
            badge(c, k.rarity, w - 76, 5, a);
            if (eq) {
                checkMark(c, w - 14, h - 11, a);
                text(c, "Equipped", w - 66, h - 14, Glass.NEON_HI, a, 0.8f);
            } else if (sel > 0.5f) {
                text(c, "Selected", w - 62, h - 14, Glass.LAVENDER, a * sel, 0.8f);
            }
            c.getMatrices().popMatrix();
        }
    }

    // ---- bottom info bar -------------------------------------------------------------------

    private void drawInfoBar(DrawContext c, float a) {
        Glass.panel(c, 12, 210, MW - 24, 68, 10, a * 0.8f, 0f);
        int dt = shownTab();
        float ca = contentAlpha() * a;
        ClientConfig cfg = ClientConfig.get();
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(contentOffset() * 0.5f, 0);

        if (dt == 0) {
            Hat h = selHat;
            boolean eq = h.id.equals(cfg.hat), owned = owned(h.id);
            Glass.tile(c, 20, 216, 56, 56, 9, ca, 0f, 0.6f);
            Glass.roundBorder(c, 20, 216, 56, 56, 9, Glass.argb(h.rarity.color, 0.8f * ca));
            HatIcon.draw(c, h, 48, 242, 2.4f, ca);
            text(c, h.displayName, 88, 219, h.rarity.color, ca, 1.25f);
            text(c, textRenderer.trimToWidth(h.description, 190), 88, 235, Glass.LAVENDER, ca, 1f);
            badge(c, h.rarity, 88, 250, ca);
            String st = eq ? "Equipped" : (owned ? "Owned" : "Locked");
            text(c, st, 88 + textRenderer.getWidth(h.rarity.label) * 0.85f + 24, 253, eq ? Glass.NEON_HI : Glass.LAVENDER, ca, 0.9f);
            button(c, B_EQUIP, MW - 132, 232, 110, 30, !owned ? "Locked" : (eq ? "Unequip" : "Equip"), ca, eq ? 0f : 0.85f, owned);
        } else {
            KillAnim k = selAnim;
            ClientConfig.AnimSettings s = cfg.settingsFor(k);
            boolean eq = k.id.equals(cfg.anim);
            text(c, k.displayName, 20, 217, k.rarity.color, ca, 1.2f);
            badge(c, k.rarity, 28 + Math.round(textRenderer.getWidth(k.displayName) * 1.2f), 216, ca);
            text(c, textRenderer.trimToWidth(k.description, 380), 20, 232, Glass.LAVENDER, ca, 0.8f);

            toggle(c, B_TGL_SOUND, 0, 60, 250, "Sound", s.sound, ca);
            toggle(c, B_TGL_FX, 1, 146, 250, "Effects", s.visual, ca);

            float dur = k.baseDuration * s.duration;
            text(c, String.format("Duration %.1fs", dur), 192, 245, Glass.LAVENDER, ca, 0.8f);
            Glass.roundRect(c, 192, 260, 100, 4, 2, Glass.argb(0x2A1560, 0.9f * ca));
            float f = (s.duration - 0.5f) / 1.0f;
            Glass.roundRect(c, 192, 260, Math.max(3, Math.round(100 * f)), 4, 2, Glass.argb(Glass.NEON, 0.95f * ca));
            int kx = 192 + Math.round(100 * f) - 4;
            float sh = Math.max(hov[B_SLIDER], dragSlider ? 1f : 0f);
            Glass.glow(c, kx, 257, 8, 10, 4, Glass.NEON, sh * ca, 2);
            Glass.roundRect(c, kx, 257, 8, 10, 4, Glass.argb(Glass.WHITE, 0.95f * ca));

            button(c, B_EQUIP, MW - 132, 216, 110, 24, eq ? "Unequip" : "Equip", ca, eq ? 0f : 0.85f, true);
            button(c, B_PREVIEW, MW - 132, 246, 110, 24, previewing ? "Stop" : "Preview", ca, 0.35f, true);
        }
        c.getMatrices().popMatrix();
    }

    // ---- preview panel ---------------------------------------------------------------------

    private void drawPreviewBack(DrawContext c, float a) {
        text(c, "PREVIEW", PX + 12, 9, Glass.NEON_HI, a, 0.9f);
        String hint = "Drag: rotate   Scroll: zoom";
        textC(c, hint, PX + PW / 2f, MH - 11, Glass.LAVENDER, a * 0.7f, 0.65f);

        float cx = SC_X + SC_W / 2f, fy = SC_Y + SC_H * 0.82f, ppb = SC_H * 0.30f;
        float z = zoom;
        // Energy platform
        float r = ppb * 0.95f * (0.9f + 0.1f * z);
        Glass.ellipse(c, cx, fy, r * 1.25f, r * 0.45f, Glass.argb(Glass.NEON, 0.10f * a));
        Glass.ellipse(c, cx, fy, r, r * 0.34f, Glass.argb(Glass.DEEP_PURPLE, 0.85f * a));
        Glass.ellipse(c, cx, fy, r * 0.72f, r * 0.24f, Glass.argb(Glass.DARK_VIOLET, 0.9f * a));
        Glass.ring(c, cx, fy, r, r * 0.34f, Glass.argb(Glass.NEON_HI, 0.95f * a), 1, 56);
        float pr = (time * 0.5f) % 1f;
        Glass.ring(c, cx, fy, r * (0.5f + pr * 0.7f), r * (0.5f + pr * 0.7f) * 0.34f, Glass.argb(Glass.NEON, (1f - pr) * 0.7f * a), 1, 40);
        for (int i = 0; i < 6; i++) {
            double ang = time * 1.1 + i * 1.0472;
            int px = Math.round(cx + (float) Math.cos(ang) * r), py = Math.round(fy + (float) Math.sin(ang) * r * 0.34f);
            c.fill(px, py, px + 2, py + 2, Glass.argb(Glass.WHITE, 0.9f * a));
        }

        if (shownTab() == 1 && previewing && ClientConfig.get().settingsFor(selAnim).visual) {
            int q = ClientConfig.get().quality;
            float qs = q == 0 ? 0.35f : (q == 1 ? 0.65f : 1f);
            c.enableScissor(Math.round(sx(SC_X)), Math.round(sy(SC_Y)), Math.round(sx(SC_X + SC_W)), Math.round(sy(SC_Y + SC_H)));
            PreviewScene.back(c, SC_X, SC_Y, SC_W, SC_H, selAnim, previewT(), a, qs, previewClock);
            c.disableScissor();
        }
    }

    private void drawPreviewFront(DrawContext c, float a) {
        float cx = SC_X + SC_W / 2f, fy = SC_Y + SC_H * 0.82f, ppb = SC_H * 0.30f;
        c.enableScissor(Math.round(sx(SC_X)), Math.round(sy(SC_Y)), Math.round(sx(SC_X + SC_W)), Math.round(sy(SC_Y + SC_H)));
        if (shownTab() == 1 && previewing && ClientConfig.get().settingsFor(selAnim).visual) {
            int q = ClientConfig.get().quality;
            float qs = q == 0 ? 0.35f : (q == 1 ? 0.65f : 1f);
            PreviewScene.front(c, SC_X, SC_Y, SC_W, SC_H, selAnim, previewT(), a, qs, previewClock);
        }
        // Equip feedback: expanding ring + rising sparkles.
        if (equipFx < 1f) {
            float u = Ease.outCubic(equipFx);
            float r = ppb * (0.5f + 1.1f * u);
            Glass.ring(c, cx, fy, r, r * 0.34f, Glass.argb(Glass.NEON_HI, (1f - equipFx) * a), 2, 56);
            for (int i = 0; i < 12; i++) {
                float ang = i * 0.5236f + PreviewScene.h(i) * 0.4f;
                float rr = ppb * (0.4f + 0.7f * PreviewScene.h(i + 11)) * u;
                float py = fy - ppb * (0.2f + 1.9f * u * (0.5f + PreviewScene.h(i + 3)));
                int px = Math.round(cx + (float) Math.cos(ang) * rr), iy = Math.round(py);
                c.fill(px, iy, px + 2, iy + 2, Glass.argb(i % 2 == 0 ? Glass.WHITE : Glass.NEON_HI, (1f - equipFx) * a));
            }
        }
        c.disableScissor();
    }

    private void drawModel(DrawContext c, float a) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null) return;

        float ppbLocal = SC_H * 0.30f;
        float t = previewT();
        boolean anim = shownTab() == 1 && previewing && ClientConfig.get().settingsFor(selAnim).visual;
        if (anim) PreviewScene.body(selAnim, t, body); else {
            body.dx = body.dy = body.yawAdd = 0f;
            body.scale = 1f;
            body.visible = true;
            body.clipAtFloor = false;
        }
        if (!body.visible) return;

        float pop = 1f + 0.05f * (float) Math.sin(Math.PI * swap) + 0.04f * (float) Math.sin(Math.PI * Math.min(1f, equipFx * 1.6f));
        float pxPerBlock = ppbLocal * zoom * body.scale * pop * curS;
        int x1 = Math.round(sx(PX)), x2 = Math.round(sx(PX + PW));
        int y1 = Math.round(sy(0)), y2 = Math.round(sy(MH));
        float boxCy = (y1 + y2) / 2f;
        float feetY = sy(SC_Y + SC_H * 0.82f);
        float boxCx = (x1 + x2) / 2f;
        float modelCx = sx(SC_X + SC_W / 2f);
        Vector3f translation = new Vector3f(
                (modelCx - boxCx) / pxPerBlock + body.dx * (ppbLocal * zoom * curS) / pxPerBlock,
                (feetY - boxCy) / pxPerBlock - body.dy * (ppbLocal * zoom * curS) / pxPerBlock,
                0f);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);

        // Face the camera with the user's rotation, restoring the real player state afterwards.
        float oBody = p.bodyYaw, oLBody = p.lastBodyYaw, oHead = p.headYaw, oLHead = p.lastHeadYaw;
        float oYaw = p.getYaw(), oPitch = p.getPitch();
        float yaw = 180f + rot + body.yawAdd;
        EntityRenderState state;
        try {
            p.bodyYaw = yaw;
            p.lastBodyYaw = yaw;
            p.headYaw = yaw;
            p.lastHeadYaw = yaw;
            p.setYaw(yaw);
            p.setPitch(0f);
            // The render state captures the yaws set above (and the hat, via LivingEntityRendererMixin).
            var renderer = mc.getEntityRenderDispatcher().getRenderer(p);
            state = renderer.getAndUpdateRenderState(p, 1.0f);
        } finally {
            p.bodyYaw = oBody;
            p.lastBodyYaw = oLBody;
            p.headYaw = oHead;
            p.lastHeadYaw = oLHead;
            p.setYaw(oYaw);
            p.setPitch(oPitch);
        }
        boolean clip = body.clipAtFloor;
        if (clip) c.enableScissor(x1, y1, x2, Math.round(feetY));
        c.addEntity(state, pxPerBlock, translation, rotation, null, x1, y1, x2, y2);
        if (clip) c.disableScissor();
    }

    // ============================================================================================
    // input
    // ============================================================================================

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing || open < 0.6f) return true;
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        float x = lx(click.x()), y = ly(click.y());
        int id = hit(x, y);
        pressedId = id;
        if (id < 0) {
            if (in(x, y, SC_X, SC_Y, SC_W, SC_H)) dragPreview = true;
            return true;
        }
        act(id, x);
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragPreview) {
            rot += (float) dx * 0.8f / Math.max(0.5f, curS);
            return true;
        }
        if (dragSlider) {
            setSlider(lx(click.x()));
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragSlider) {
            ClientConfig.save();
            dragSlider = false;
        }
        dragPreview = false;
        pressedId = -1;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        float x = lx(mouseX), y = ly(mouseY);
        if (in(x, y, PX, 0, PW, MH)) {
            zoomTarget = Math.max(0.6f, Math.min(1.7f, zoomTarget + (float) vertical * 0.1f));
            return true;
        }
        if (shownTab() == 0 && in(x, y, LIST_X, LIST_Y, LIST_W, LIST_H)) {
            scrollTarget = Math.max(0f, Math.min(maxScroll(), scrollTarget - (float) vertical * 24f));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private void setSlider(float x) {
        float f = Math.max(0f, Math.min(1f, (x - 192f) / 100f));
        ClientConfig.get().settingsFor(selAnim).duration = 0.5f + f * 1.0f;
    }

    private void switchTab(int target) {
        if (target == tab) return;
        prevTab = tab;
        tab = target;
        tabDir = target > prevTab ? 1 : -1;
        tabAnim = 0f;
        scrollTarget = 0f;
        stopPreview();
        ClientConfig cfg = ClientConfig.get();
        shownHat = Hat.byId(cfg.hat);                 // KILL DEATH shows what you actually wear
        if (tab == 0) shownHat = Hat.byId(cfg.hat);
        ClientLoadouts.setPreview(true, shownHat);
        Sfx.click();
    }

    private void act(int id, float x) {
        ClientConfig cfg = ClientConfig.get();
        switch (id) {
            case B_CLOSE -> close();
            case B_TAB_HAT -> switchTab(0);
            case B_TAB_KD -> switchTab(1);
            case B_UISOUND -> {
                cfg.uiSound = !cfg.uiSound;
                ClientConfig.save();
                Sfx.click();
            }
            case B_QUALITY -> {
                cfg.quality = (cfg.quality + 1) % 3;
                ClientConfig.save();
                Sfx.click();
            }
            case B_EQUIP -> toggleEquip();
            case B_PREVIEW -> {
                Sfx.click();
                if (previewing) stopPreview();
                else {
                    previewing = true;
                    previewClock = 0f;
                    previewLastT = 0f;
                    previewHold = 0f;
                    Sfx.previewStart();
                }
            }
            case B_TGL_SOUND -> {
                ClientConfig.AnimSettings s = cfg.settingsFor(selAnim);
                s.sound = !s.sound;
                ClientConfig.save();
                Sfx.click();
            }
            case B_TGL_FX -> {
                ClientConfig.AnimSettings s = cfg.settingsFor(selAnim);
                s.visual = !s.visual;
                ClientConfig.save();
                Sfx.click();
            }
            case B_SLIDER -> {
                dragSlider = true;
                setSlider(x);
            }
            default -> {
                if (id >= B_CELL && id < B_CELL + Hat.values().length) {
                    Hat h = Hat.values()[id - B_CELL];
                    if (h != selHat) swap = 0f;
                    selHat = h;
                    shownHat = h;
                    ClientLoadouts.setPreview(true, shownHat);
                    Sfx.click();
                } else if (id >= B_CARD && id < B_CARD + KillAnim.values().length) {
                    KillAnim k = KillAnim.values()[id - B_CARD];
                    if (k != selAnim) stopPreview();
                    selAnim = k;
                    Sfx.click();
                }
            }
        }
    }

    private void toggleEquip() {
        ClientConfig cfg = ClientConfig.get();
        if (tab == 0) {
            if (!owned(selHat.id)) return;
            boolean eq = selHat.id.equals(cfg.hat);
            ClientLoadouts.equipLocal(eq ? null : selHat, KillAnim.byId(cfg.anim));
            shownHat = eq ? null : selHat;
            ClientLoadouts.setPreview(true, shownHat);
            if (eq) Sfx.unequip();
            else {
                Sfx.equip();
                equipFx = 0f;
            }
        } else {
            boolean eq = selAnim.id.equals(cfg.anim);
            ClientLoadouts.equipLocal(Hat.byId(cfg.hat), eq ? null : selAnim);
            if (eq) Sfx.unequip();
            else {
                Sfx.equip();
                equipFx = 0f;
            }
        }
    }
}
