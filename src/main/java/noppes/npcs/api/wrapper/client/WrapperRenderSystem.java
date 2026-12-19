package noppes.npcs.api.wrapper.client;

import noppes.npcs.util.LegacyRenderCompat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.api.client.IRenderSystem;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.shared.client.gui.components.custom.CustomGuiEntityDisplay;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.client.renderer.obj.ParameterizedModel;
import noppes.npcs.util.ValueUtil;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class WrapperRenderSystem implements IRenderSystem {

    private final Minecraft minecraft;

    public WrapperRenderSystem(Minecraft mc) { this.minecraft = mc; }

    @Override
    public void enableBlend() { LegacyRenderCompat.noop(); }

    @Override
    public void disableBlend() { LegacyRenderCompat.noop(); }

    @Override
    public PoseStack pushPose(GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        // 2026-12-19 26.1 GUI 只有 2D 矩阵栈 保留旧 API 返回类型给调用方兼容
        return new PoseStack();
    }

    @Override
    public PoseStack popPose(GuiGraphicsExtractor graphics) {
        graphics.pose().popMatrix();
        return new PoseStack();
    }

    @Override
    public void color(float red, float green, float blue, float alpha) { LegacyRenderCompat.noop(red, green, blue, alpha); }

    @Override
    public void translate(GuiGraphicsExtractor graphics, float x, float y, float z) { graphics.pose().translate(x, y); }

    @Override
    public void scale(GuiGraphicsExtractor graphics, float x, float y, float z) { graphics.pose().scale(x, y); }

    @Override
    public void rotate(GuiGraphicsExtractor graphics, float angle, float axisX, float axisY, float axisZ) {
        if (angle != 0.0f) {
            org.joml.Matrix3x2fStack matrixStack = graphics.pose();
            if (axisX != 0.0f) { noppes.npcs.util.LegacyRenderCompat.noop(); }
            if (axisY != 0.0f) { noppes.npcs.util.LegacyRenderCompat.noop(); }
            if (axisZ != 0.0f) { noppes.npcs.util.LegacyRenderCompat.noop(); }
        }
    }

    @Override
    public void drawString(GuiGraphicsExtractor graphics, String text, float x, float y, int color, boolean dropShadow) {
        if (text == null || text.isEmpty()) { return; }
        graphics.text(minecraft.font, text, (int)x, (int)y, color, dropShadow);
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, int left, int top, int width, int height, int color) {
        graphics.fill(left, top, left + width, top + height, color);
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, int left, int top, int width, int height, float red, float green, float blue, float alpha) {
        if (alpha <= 0.0f) { return; } else if (alpha > 1.0f) { alpha = 1.0f; }
        if (red < 0.0f) { red = 0.0f; } else if (red > 1.0f) { red = 1.0f; }
        if (green < 0.0f) { green = 0.0f; } else if (green > 1.0f) { green = 1.0f; }
        if (blue < 0.0f) { blue = 0.0f; } else if (blue > 1.0f) { blue = 1.0f; }
        int color = Mth.ceil(red * 255.0F) | Mth.ceil(green * 255.0F) << 8 | Mth.ceil(blue * 255.0F) << 16 | Mth.ceil(alpha * 255.0F) << 24;
        graphics.fill(left, top, left + width, top + height, color);
    }

    @Override
    public void drawTexture(GuiGraphicsExtractor graphics, String Identifier, float x, float y, int u, int v, float width, float height, boolean revers) {
        if (Identifier == null || Identifier.isEmpty()) { return; }
        net.minecraft.resources.Identifier location = net.minecraft.resources.Identifier.parse(Identifier);
        float u0 = (revers ? u + width : u) / 256.0F;
        float u1 = (revers ? u : u + width) / 256.0F;
        float v0 = v / 256.0F;
        float v1 = (v + height) / 256.0F;
        // 26.1 的 blit 目标尺寸只收整数 半像素位置用矩阵保留 分数尺寸取最近整数像素
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        try {
            graphics.blit(location, 0, 0, Math.round(width), Math.round(height), u0, u1, v0, v1);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    @Override
    public void renderEntity(GuiGraphicsExtractor graphics, Entity entity, int x, int y, float scale, int yaw, int pitch, int followCursor) {
        Entity e = null;
        if (entity instanceof Entity) { e = entity; }
        if (entity instanceof IEntity<?> iEntity) { e = iEntity.getMCEntity(); }
        if (e == null) { return; }
        CustomGuiEntityDisplay.drawEntity(graphics, e, 0, 0, scale, yaw, pitch,
                (int) minecraft.mouseHandler.xpos(), (int) minecraft.mouseHandler.ypos(),
                x, y, followCursor, true);
    }

    @Override
    public void drawOBJ(GuiGraphicsExtractor graphics, String Identifier, List<String> visibleMeshes, Map<String, Identifier> materialTextures, int lightMap, int overlay) {
        if (Identifier == null || Identifier.isEmpty()) { return; }
        Matrix4f transform = ModelBuffer.guiMatrix(graphics);
        ParameterizedModel model = ModelBuffer.getParameterizedModel(net.minecraft.resources.Identifier.parse(Identifier), visibleMeshes, materialTextures, false, 0);
        ModelBuffer.submitGui(graphics, model, transform,
                ValueUtil.correctInt(lightMap, 0, LightCoordsUtil.FULL_BRIGHT),
                ValueUtil.correctInt(overlay, 0, OverlayTexture.NO_OVERLAY));
    }

}
