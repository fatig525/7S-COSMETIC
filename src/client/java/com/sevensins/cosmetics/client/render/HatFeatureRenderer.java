package com.sevensins.cosmetics.client.render;

import com.sevensins.cosmetics.SevenSinsCosmetics;
import com.sevensins.cosmetics.data.Hat;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Draws the equipped hat as real geometry attached to the player's head model part, so it follows
 * head rotation, sneaking, swimming, etc. Works for any biped/player renderer (including other players).
 */
public class HatFeatureRenderer extends FeatureRenderer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {
    private static final Identifier WHITE = Identifier.of(SevenSinsCosmetics.MOD_ID, "textures/entity/white.png");
    private static final float PX = 1f / 16f;

    public HatFeatureRenderer(FeatureRendererContext<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> ctx) {
        super(ctx);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       LivingEntityRenderState state, float limbAngle, float limbDistance) {
        Hat hat = ((RenderStateExt) state).sevensins$getHat();
        if (hat == null || state.invisible) return;
        Object model = getContextModel();
        if (!(model instanceof BipedEntityModel<?> biped)) return;

        List<HatShapes.Box> boxes = HatShapes.of(hat);
        float age = state.age;

        matrices.push();
        biped.head.applyTransform(matrices);
        matrices.scale(PX, PX, PX);

        // Gentle float for the halo.
        if (hat == Hat.ANGEL_HALO) matrices.translate(0f, (float) Math.sin(age * 0.08f) * 0.6f - 0.3f, 0f);

        final int bodyLight = light;
        final float spin = age * 2.2f;

        // Opaque-ish body pass and emissive pass are separate render layers.
        queue.submitCustom(matrices, RenderLayer.getEntityTranslucent(WHITE), (entry, vc) ->
                emit(entry, vc, boxes, false, bodyLight, spin));
        queue.submitCustom(matrices, RenderLayer.getEntityTranslucentEmissive(WHITE), (entry, vc) ->
                emit(entry, vc, boxes, true, LightmapTextureManager.MAX_LIGHT_COORDINATE, spin));

        matrices.pop();
    }

    private static void emit(MatrixStack.Entry entry, VertexConsumer vc, List<HatShapes.Box> boxes,
                             boolean emissivePass, int light, float spinDeg) {
        for (HatShapes.Box box : boxes) {
            if (box.emissive() != emissivePass) continue;
            if (box.group() == HatShapes.GROUP_ORBIT) {
                // Rotate this box about the head's vertical axis.
                Matrix4f m = new Matrix4f(entry.getPositionMatrix());
                m.rotateY((float) Math.toRadians(spinDeg));
                drawBox(entry, m, vc, box, light);
            } else {
                drawBox(entry, entry.getPositionMatrix(), vc, box, light);
            }
        }
    }

    private static void drawBox(MatrixStack.Entry entry, Matrix4f m, VertexConsumer vc,
                                HatShapes.Box b, int light) {
        float x0 = b.x0(), y0 = b.y0(), z0 = b.z0(), x1 = b.x1(), y1 = b.y1(), z1 = b.z1();
        int c = b.argb();
        boolean glow = b.emissive();
        // y points DOWN in head space, so "top" is -y.
        face(entry, m, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, shade(c, glow, 1.00f), light);
        face(entry, m, vc, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, shade(c, glow, 0.50f), light);
        face(entry, m, vc, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, shade(c, glow, 0.80f), light);
        face(entry, m, vc, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, shade(c, glow, 0.80f), light);
        face(entry, m, vc, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, shade(c, glow, 0.65f), light);
        face(entry, m, vc, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, shade(c, glow, 0.65f), light);
    }

    private static int shade(int argb, boolean glow, float f) {
        if (glow) return argb;
        int a = argb >>> 24 & 0xFF;
        int r = (int) ((argb >> 16 & 0xFF) * f);
        int g = (int) ((argb >> 8 & 0xFF) * f);
        int bl = (int) ((argb & 0xFF) * f);
        return a << 24 | r << 16 | g << 8 | bl;
    }

    private static void face(MatrixStack.Entry entry, Matrix4f m, VertexConsumer vc,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz, int color, int light) {
        v(entry, m, vc, ax, ay, az, 0f, 0f, nx, ny, nz, color, light);
        v(entry, m, vc, bx, by, bz, 0f, 1f, nx, ny, nz, color, light);
        v(entry, m, vc, cx, cy, cz, 1f, 1f, nx, ny, nz, color, light);
        v(entry, m, vc, dx, dy, dz, 1f, 0f, nx, ny, nz, color, light);
    }

    private static void v(MatrixStack.Entry entry, Matrix4f m, VertexConsumer vc,
                          float x, float y, float z, float u, float v,
                          float nx, float ny, float nz, int color, int light) {
        vc.vertex(m, x, y, z)
                .color(color)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, nx, ny, nz);
    }
}
