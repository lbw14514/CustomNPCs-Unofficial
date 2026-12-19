package noppes.npcs.client.gui.yellow_de.data;

import noppes.npcs.client.compat.GuiLegacyCompat;

import net.minecraft.client.renderer.rendertype.RenderTypes;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.ARGB;
import noppes.npcs.api.util.IRayTraceRotate;
import noppes.npcs.api.util.IRayTraceVec;
import noppes.npcs.client.ClientProxy;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.util.Util;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class UtilYDE {

    public static final ClientProxy.FontContainer FONT = new ClientProxy.FontContainer("JetBrainsMono", 12);
    public static final ClientProxy.FontContainer FONT_HEADLINE = new ClientProxy.FontContainer("JetBrainsMono", 18);

    /**
     * @param p0 - start point
     * @param p1 - end point
     * @param hovered - is hovered
     * @param turned - is turned
     */
    public static void renderSpline(GuiGraphicsExtractor graphics, float[] p0, float[] p1, boolean hovered, boolean turned, int color, float zDepth) {
        // 2026-12-19 有坑 26.1 移除了立即渲染线段管线，曲线改为沿采样点画 2D 像素
        int r = ARGB.red(color);
        int g = ARGB.green(color);
        int b = ARGB.blue(color);
        int alpha = hovered ? 192 : 148;
        int argb = (alpha << 24) | (r << 16) | (g << 8) | b;
        List<float[]> points = new ArrayList<>();
        if (p0[0] == p1[0] || p0[1] == p1[1]) {
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(p1[0] - p0[0]), Math.abs(p1[1] - p0[1]))));
            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps;
                points.add(new float[] { p0[0] + (p1[0] - p0[0]) * t, p0[1] + (p1[1] - p0[1]) * t });
            }
        }
        else {
            int steps = Math.max(8, (int) (Math.min(Math.abs(p0[0] - p1[0]), Math.abs(p0[1] - p1[1]))));
            float x3 = p0[0] + (p1[0] - p0[0]) / 2.0f;
            float y3 = (p1[1] - p0[1]) / 40.0f;
            if (turned) {
                float[] p2 = new float[]{ p0[0] + (p0[0] > p1[0] ? 5 : -5), p0[1] + (p0[1] > p1[1] ? -5 : 5)};
                float[] p5 = new float[]{ p1[0] + (p0[0] > p1[0] ? -5 : 5), p1[1] + (p0[1] > p1[1] ? 5 : -5)};
                IRayTraceRotate angles = Util.instance.getAngles3D(p0[0], 0, p0[1], p1[0], 0, p1[1]);
                IRayTraceVec pos0 = Util.instance.getPosition(p0[0], 0, p0[1], angles.getYaw() / 2.0d, 0, angles.getRadiusXZ() * 0.25);
                IRayTraceVec pos1 = Util.instance.getPosition(p1[0], 0, p1[1], 180.0d + angles.getYaw() / 2.0d, 0, angles.getRadiusXZ() * 0.25);
                float[] p3 = new float[] {(float) pos0.getX(), (float) pos0.getZ()};
                float[] p4 = new float[] {(float) pos1.getX(), (float) pos1.getZ()};
                points = quinticBezier(p0, p2, p3, p4, p5, p1, steps);
            }
            else {
                points = cubicBezier(p0,
                        new float[] { x3, p0[1] + y3 },
                        new float[] { x3, p1[1] - y3 },
                        p1, steps);
            }
        }
        for (float[] pt : points) {
            int px = Math.round(pt[0]);
            int py = Math.round(pt[1]);
            graphics.fill(px, py, px + 1, py + 1, argb);
        }
    }

    public static List<float[]> quinticBezier(float[] p0, float[] p1, float[] p2,
                                              float[] p3, float[] p4, float[] p5,
                                              int segments) {
        List<float[]> points = new ArrayList<>();
        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            float iT = 1 - t;
            // B(t) = Σ C(5,k) * (1-t)^(5-k) * t^k * Pk
            // C(5,k) = 5! / (k! * (5-k)!)
            // k=0: 1, k=1: 5, k=2: 10, k=3: 10, k=4: 5, k=5: 1
            float c0 = (float) Math.pow(iT, 5.0f);                                  // (1-t)^5 * 1
            float c1 = 5.2f * (float) Math.pow(iT, 4.0f) * t;                       // (1-t)^4 * t * 5
            float c2 = 10 * (float) Math.pow(iT, 3.0f) * (float) Math.pow(t, 2.0f); // (1-t)^3 * t^2 * 10
            float c3 = 10 * (float) Math.pow(iT, 2.0f) * (float) Math.pow(t, 3.0f); // (1-t)^2 * t^3 * 10
            float c4 = 4.8f * iT * (float) Math.pow(t, 4.0f);                       // (1-t) * t^4 * 5
            float c5 = (float) Math.pow(t, 5.0f);                                   // t^5 * 1

            float x = c0 * p0[0] + c1 * p1[0] + c2 * p2[0] + c3 * p3[0] + c4 * p4[0] + c5 * p5[0];
            float y = c0 * p0[1] + c1 * p1[1] + c2 * p2[1] + c3 * p3[1] + c4 * p4[1] + c5 * p5[1];

            points.add(new float[] { x, y });
        }
        return points;
    }

    public static List<float[]> cubicBezier(float[] p0, float[] p1, float[] p2, float[] p3, int segments) {
        List<float[]> points = new ArrayList<>();
        for (int i = 0; i <= segments; i++) {
            float t = i / (float)segments;
            float iT = 1 - t;
            // B(t) = (1-t)³P₀ + 3(1-t)²tP₁ + 3(1-t)t²P₂ + t³P₃
            float x = iT * iT * iT * p0[0] + 3 * iT * iT * t * p1[0] + 3 * iT * t * t * p2[0] + t * t * t * p3[0];
            float y = iT * iT * iT * p0[1] + 3 * iT * iT * t * p1[1] + 3 * iT * t * t * p2[1] + t * t * t * p3[1];
            points.add(new float[] { x, y });
        }
        return points;
    }

    public static void renderDot(GuiGraphicsExtractor graphics, float[] point, float scale, boolean hovered, int color) {
        int tint = GuiLegacyCompat.color(ARGB.red(color) / 255.0F, ARGB.green(color) / 255.0F, ARGB.blue(color) / 255.0F, hovered ? 1.0F : 0.75F);
        org.joml.Matrix3x2fStack matrixStack = graphics.pose();
        matrixStack.pushMatrix();
        matrixStack.translate(point[0] - 3.5f * scale, point[1] - 3.5f * scale);
        matrixStack.scale(0.5f * scale, 0.5f * scale);
        graphics.blit(RenderPipelines.GUI_TEXTURED, GuiBasic.INFO, 0, 0, (float)(0), (float)(18), 14, 14, 256, 256, tint);
        matrixStack.popMatrix();
    }

    public static void fill(GuiGraphicsExtractor graphics,
                            float x0, float y0, float x1, float y1,
                            float r, float g, float b, float a) {
        // 26.1 没有立即渲染顶点，改用 2D 填充
        int ci = (toByte(a) << 24) | (toByte(r) << 16) | (toByte(g) << 8) | toByte(b);
        graphics.fill(Math.round(Math.min(x0, x1)), Math.round(Math.min(y0, y1)), Math.round(Math.max(x0, x1)), Math.round(Math.max(y0, y1)), ci);
    }

    private static int toByte(float v) {
        return (int) (Math.max(0.0f, Math.min(1.0f, v)) * 255.0f + 0.5f);
    }

}
