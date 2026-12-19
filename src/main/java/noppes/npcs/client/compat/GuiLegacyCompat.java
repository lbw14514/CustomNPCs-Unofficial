package noppes.npcs.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import noppes.npcs.entity.EntityNPCInterface;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// 26.1 GUI 只提交延迟状态 旧着色器颜色和线段顶点不能直接重放 这里集中换算成颜色与延迟图元
public final class GuiLegacyCompat {

    private GuiLegacyCompat() {
    }

    public static int color(float red, float green, float blue, float alpha) {
        return ARGB.colorFromFloat(Mth.clamp(alpha, 0.0F, 1.0F), Mth.clamp(red, 0.0F, 1.0F),
                Mth.clamp(green, 0.0F, 1.0F), Mth.clamp(blue, 0.0F, 1.0F));
    }

    public static int alpha(int rgb, float alpha) {
        return ARGB.multiply(rgb, ARGB.white(Mth.clamp(alpha, 0.0F, 1.0F)));
    }

    public static void drawLine(GuiGraphicsExtractor graphics, Matrix4f transform,
                                float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        Vector3f begin = transform.transformPosition(new Vector3f(x0, y0, z0));
        Vector3f end = transform.transformPosition(new Vector3f(x1, y1, z1));
        float dx = end.x - begin.x;
        float dy = end.y - begin.y;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01F) { return; }
        Matrix3x2f line = new Matrix3x2f().translate(begin.x, begin.y).rotate((float) Math.atan2(dy, dx));
        graphics.pose().pushMatrix();
        graphics.pose().set(line);
        graphics.fill(0, 0, Math.max(1, Math.round(length)), 1, color);
        graphics.pose().popMatrix();
    }

    public static void drawLineBox(GuiGraphicsExtractor graphics, Matrix4f transform, AABB box,
                                   float red, float green, float blue, float alpha) {
        int color = color(red, green, blue, alpha);
        float x0 = (float) box.minX, y0 = (float) box.minY, z0 = (float) box.minZ;
        float x1 = (float) box.maxX, y1 = (float) box.maxY, z1 = (float) box.maxZ;
        drawLine(graphics, transform, x0, y0, z0, x1, y0, z0, color);
        drawLine(graphics, transform, x1, y0, z0, x1, y0, z1, color);
        drawLine(graphics, transform, x1, y0, z1, x0, y0, z1, color);
        drawLine(graphics, transform, x0, y0, z1, x0, y0, z0, color);
        drawLine(graphics, transform, x0, y1, z0, x1, y1, z0, color);
        drawLine(graphics, transform, x1, y1, z0, x1, y1, z1, color);
        drawLine(graphics, transform, x1, y1, z1, x0, y1, z1, color);
        drawLine(graphics, transform, x0, y1, z1, x0, y1, z0, color);
        drawLine(graphics, transform, x0, y0, z0, x0, y1, z0, color);
        drawLine(graphics, transform, x1, y0, z0, x1, y1, z0, color);
        drawLine(graphics, transform, x1, y0, z1, x1, y1, z1, color);
        drawLine(graphics, transform, x0, y0, z1, x0, y1, z1, color);
    }

    public static void fillHorizontalGradient(GuiGraphicsExtractor graphics, float left, float top,
                                              float right, float bottom, int colorLeft, int colorRight) {
        int x0 = Math.round(Math.min(left, right));
        int x1 = Math.round(Math.max(left, right));
        int y0 = Math.round(Math.min(top, bottom));
        int y1 = Math.round(Math.max(top, bottom));
        if (x1 <= x0 || y1 <= y0) { return; }
        int width = x1 - x0;
        for (int i = 0; i < width; i++) {
            float t = width == 1 ? 0.0F : i / (float) (width - 1);
            int a = Math.round(Mth.lerp(t, ARGB.alpha(colorLeft), ARGB.alpha(colorRight)));
            int r = Math.round(Mth.lerp(t, ARGB.red(colorLeft), ARGB.red(colorRight)));
            int g = Math.round(Mth.lerp(t, ARGB.green(colorLeft), ARGB.green(colorRight)));
            int b = Math.round(Mth.lerp(t, ARGB.blue(colorLeft), ARGB.blue(colorRight)));
            graphics.fill(x0 + i, y0, x0 + i + 1, y1, ARGB.color(a, r, g, b));
        }
    }

    public static void drawDashedBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        int step = 5;
        int offset = (int) ((System.currentTimeMillis() % (step * 100L)) / (step * 10L)) - step;
        int u = offset;
        while (u < width) {
            int s = x + Mth.clamp(u, 0, width);
            int e = x + Mth.clamp(u + step, 0, width);
            graphics.fill(s, y, e, y + 1, color);
            u += 2 * step;
        }
        u = u - width - 2 * step;
        int right = x + width;
        while (u < height) {
            int s = y + Mth.clamp(u, 0, height);
            int e = y + Mth.clamp(u + step, 0, height + 1);
            graphics.fill(right, s, right + 1, e, color);
            u += 2 * step;
        }
        u = -1 * (u - height) + step;
        int bottom = y + height + 1;
        while (u > -width - step) {
            int s = x + Mth.clamp(u, -width, 0);
            int e = x + Mth.clamp(u + step, -width, 0);
            graphics.fill(s, bottom, e, bottom + 1, color);
            u -= 2 * step;
        }
        u += width + 2 * step;
        while (u > -height - step) {
            int s = bottom - height + Mth.clamp(u, -height, 0);
            int e = bottom - height + Mth.clamp(u + step, -height, 0);
            graphics.fill(x, s, x + 1, e, color);
            u -= 2 * step;
        }
    }

    // 旧版直接把实体提交到当前 GUI 矩阵 26.1 改为离屏提取渲染状态 坐标和朝向仍按旧预览规则计算
    public static void renderEntity(GuiGraphicsExtractor graphics, Entity entity, double x, double y, float zoomed,
                                    int rotation, int vertical, double xMouse, double yMouse,
                                    float guiLeft, float guiTop, int followCursor, boolean showRiders) {
        if (entity == null) { return; }
        EntityNPCInterface npc = entity instanceof EntityNPCInterface npcEntity ? npcEntity : null;
        LivingEntity living = entity instanceof LivingEntity livingEntity ? livingEntity : null;
        float oldYaw = entity.getYRot();
        float oldPitch = entity.getXRot();
        float oldBody = 0.0F, oldHead = 0.0F, oldHeadOld = 0.0F;
        if (living != null) {
            oldBody = living.yBodyRot;
            oldHead = living.yHeadRot;
            oldHeadOld = living.yHeadRotO;
        }
        int oldOrientation = 0;
        int oldShowName = 0;
        try {
            float factor = entity.getBbHeight() > 2.4D ? 2.0F / entity.getBbHeight() : 1.0F;
            float dx = guiLeft + (float) x - (float) xMouse;
            float eyeScale = entity.getEyeHeight() > 0.0F ? entity.getBbHeight() / entity.getEyeHeight() : 1.0F;
            float dy = (guiTop + (float) y - 50.0F * factor * zoomed) * eyeScale - (float) yMouse;
            if (followCursor == 0 || followCursor == 2) {
                entity.setYRot((float) Math.atan(dx / 80.0F) * 40.0F + rotation);
            } else {
                entity.setYRot(followCursor == 1 ? 0.0F : rotation);
            }
            if (followCursor == 0 || followCursor == 3) {
                entity.setXRot(-((float) Math.atan(dy / 40.0F)) * 20.0F);
            } else {
                entity.setXRot(followCursor == 1 ? 0.0F : vertical);
            }
            if (living != null) {
                living.yHeadRotO = entity.getYRot();
                living.yHeadRot = entity.getYRot();
                living.yBodyRot = entity.getYRot();
            }
            if (npc != null) {
                oldOrientation = npc.ais.orientation;
                npc.ais.orientation = (int) entity.getYRot();
                oldShowName = npc.display.getShowName();
                npc.display.setShowName(1);
            }

            EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            EntityRenderState state = dispatcher.extractEntity(entity, 1.0F);
            state.shadowPieces.clear();
            state.outlineColor = 0;
            if (state instanceof LivingEntityRenderState livingState) {
                livingState.bodyRot = entity.getYRot();
                livingState.yRot = entity.getYRot();
                livingState.xRot = entity.getXRot();
            }
            Quaternionf orientation = new Quaternionf().rotateY((float) Math.PI);
            orientation.mul(new Quaternionf().rotateZ((float) Math.PI));
            if (followCursor == 1) {
                orientation.mul(new Quaternionf().rotateY((float) Math.toRadians(-rotation)));
                orientation.mul(new Quaternionf().rotateX((float) Math.toRadians(-vertical)));
            }
            float size = 30.0F * factor * zoomed;
            int centerX = Math.round(guiLeft + (float) x);
            int centerY = Math.round(guiTop + (float) y);
            // 离屏贴图按矩形尺寸分配 限制预览框避免高缩放配置或异常实体尺寸把显存撑爆
            int halfWidth = Mth.clamp(Mth.ceil(size * 2.0F), 32, 256);
            int top = Mth.clamp(Mth.ceil(size * 3.0F), 64, 384);
            int bottomPad = Mth.clamp(Mth.ceil(size), 16, 128);
            graphics.entity(state, size, new Vector3f(), orientation, null,
                    centerX - halfWidth, centerY - top, centerX + halfWidth, centerY + bottomPad);
        } finally {
            entity.setYRot(oldYaw);
            entity.setXRot(oldPitch);
            if (living != null) {
                living.yBodyRot = oldBody;
                living.yHeadRot = oldHead;
                living.yHeadRotO = oldHeadOld;
            }
            if (npc != null) {
                npc.ais.orientation = oldOrientation;
                npc.display.setShowName(oldShowName);
            }
        }
    }
}
