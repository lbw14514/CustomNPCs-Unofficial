package noppes.npcs.api.wrapper.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.api.client.IRenderSystem;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.client.compat.ScriptGuiRenderCompat;
import noppes.npcs.shared.client.gui.components.custom.CustomGuiEntityDisplay;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.client.renderer.obj.ParameterizedModel;
import noppes.npcs.util.ValueUtil;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class WrapperRenderSystem implements IRenderSystem {

    private final Minecraft minecraft;
    private final ScriptGuiRenderCompat scriptRender;

    // GUI 延迟渲染不再有全局着色器颜色和混合开关 这里按脚本调用记录状态再写进每个图元
    private float colorRed = 1.0F;
    private float colorGreen = 1.0F;
    private float colorBlue = 1.0F;
    private float colorAlpha = 1.0F;
    // 默认开启混合 保持当前移植版 GUI 贴图的透明表现 旧脚本大多也会先显式 enableBlend
    private boolean blend = true;

    // 26.1 的图形 pose 只有二维仿射 脚本的 Z 平移缩放和 X/Y 旋转需要在外面保留完整三维矩阵
    private GuiGraphicsExtractor poseGraphics;
    private Matrix3x2f poseBase;
    private final Deque<Matrix4f> scriptPoses = new ArrayDeque<>();

    public WrapperRenderSystem(Minecraft mc) {
        this.minecraft = mc;
        this.scriptRender = new ScriptGuiRenderCompat(mc);
    }

    @Override
    public void enableBlend() { blend = true; }

    @Override
    public void disableBlend() { blend = false; }

    @Override
    public PoseStack pushPose(GuiGraphicsExtractor graphics) {
        ensureScriptPose(graphics);
        graphics.pose().pushMatrix();
        scriptPoses.push(new Matrix4f(scriptPoses.peek()));
        syncPose(graphics);
        // 返回的占位栈不参与变换 脚本应继续调用本类带 graphics 的方法
        return new PoseStack();
    }

    @Override
    public PoseStack popPose(GuiGraphicsExtractor graphics) {
        ensureScriptPose(graphics);
        if (scriptPoses.size() <= 1) {
            // 没有对应压栈时交给原生栈抛错 与旧版越界行为一致
            graphics.pose().popMatrix();
            return new PoseStack();
        }
        scriptPoses.pop();
        graphics.pose().popMatrix();
        syncPose(graphics);
        return new PoseStack();
    }

    @Override
    public void color(float red, float green, float blue, float alpha) {
        colorRed = clampColor(red);
        colorGreen = clampColor(green);
        colorBlue = clampColor(blue);
        colorAlpha = clampColor(alpha);
    }

    @Override
    public void translate(GuiGraphicsExtractor graphics, float x, float y, float z) {
        ensureScriptPose(graphics);
        scriptPoses.peek().translate(x, y, z);
        syncPose(graphics);
    }

    @Override
    public void scale(GuiGraphicsExtractor graphics, float x, float y, float z) {
        ensureScriptPose(graphics);
        scriptPoses.peek().scale(x, y, z);
        syncPose(graphics);
    }

    @Override
    public void rotate(GuiGraphicsExtractor graphics, float angle, float axisX, float axisY, float axisZ) {
        // 旧实现 angle 只当开关 真正的角度是 axisX/Y/Z 且按 X、Y、Z 顺序右乘
        if (angle == 0.0F) { return; }
        ensureScriptPose(graphics);
        Matrix4f pose = scriptPoses.peek();
        if (axisX != 0.0F) { pose.rotateX((float)Math.toRadians(axisX)); }
        if (axisY != 0.0F) { pose.rotateY((float)Math.toRadians(axisY)); }
        if (axisZ != 0.0F) { pose.rotateZ((float)Math.toRadians(axisZ)); }
        syncPose(graphics);
    }

    @Override
    public void drawString(GuiGraphicsExtractor graphics, String text, float x, float y, int color, boolean dropShadow) {
        if (text == null || text.isEmpty()) { return; }
        scriptRender.sealObj(graphics);
        // 旧版 x/y 就是按 int 像素绘制 这里不改变字体基线对齐
        if (blend) {
            graphics.text(minecraft.font, text, (int)x, (int)y, modulateColor(color), dropShadow);
        } else {
            scriptRender.drawText(graphics, minecraft.font, text, (int)x, (int)y, modulateColor(color), dropShadow);
        }
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, int left, int top, int width, int height, int color) {
        scriptRender.sealObj(graphics);
        graphics.fill(blend ? RenderPipelines.GUI : ScriptGuiRenderCompat.noBlendFill(), left, top, left + width, top + height, modulateColor(color));
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, int left, int top, int width, int height, float red, float green, float blue, float alpha) {
        if (alpha <= 0.0f) { return; } else if (alpha > 1.0f) { alpha = 1.0f; }
        scriptRender.sealObj(graphics);
        if (red < 0.0f) { red = 0.0f; } else if (red > 1.0f) { red = 1.0f; }
        if (green < 0.0f) { green = 0.0f; } else if (green > 1.0f) { green = 1.0f; }
        if (blue < 0.0f) { blue = 0.0f; } else if (blue > 1.0f) { blue = 1.0f; }
        int color = Mth.ceil(red * 255.0F) | Mth.ceil(green * 255.0F) << 8 | Mth.ceil(blue * 255.0F) << 16 | Mth.ceil(alpha * 255.0F) << 24;
        graphics.fill(blend ? RenderPipelines.GUI : ScriptGuiRenderCompat.noBlendFill(), left, top, left + width, top + height, modulateColor(color));
    }

    @Override
    public void drawTexture(GuiGraphicsExtractor graphics, String Identifier, float x, float y, int u, int v, float width, float height, boolean revers) {
        if (Identifier == null || Identifier.isEmpty() || width == 0.0F || height == 0.0F) { return; }
        scriptRender.sealObj(graphics);
        ensureScriptPose(graphics);
        net.minecraft.resources.Identifier location = net.minecraft.resources.Identifier.parse(Identifier);
        float u0 = (revers ? u + width : u) / 256.0F;
        float u1 = (revers ? u : u + width) / 256.0F;
        float v0 = v / 256.0F;
        float v1 = (v + height) / 256.0F;
        AbstractTexture texture = minecraft.getTextureManager().getTexture(location);
        // blit 顶点只收整数 用 1x1 基准把分数位置和尺寸全部放进矩阵 小于半像素也不会四舍五入消失
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        pose.translate(x, y);
        pose.scale(width, height);
        RenderPipeline pipeline = blend ? RenderPipelines.GUI_TEXTURED : RenderPipelines.GUI_OPAQUE_TEXTURED_BACKGROUND;
        graphics.submitGuiElementRenderState(new BlitRenderState(pipeline,
                TextureSetup.singleTexture(texture.getTextureView(), texture.getSampler()),
                pose, 0, 0, 1, 1, u0, u1, v0, v1, modulateColor(0xFFFFFFFF), graphics.peekScissorStack()));
    }

    @Override
    public void renderEntity(GuiGraphicsExtractor graphics, Entity entity, int x, int y, float scale, int yaw, int pitch, int followCursor) {
        Entity e = null;
        if (entity instanceof Entity) { e = entity; }
        if (entity instanceof IEntity<?> iEntity) { e = iEntity.getMCEntity(); }
        if (e == null) { return; }
        scriptRender.sealObj(graphics);
        CustomGuiEntityDisplay.drawEntity(graphics, e, 0, 0, scale, yaw, pitch,
                (int) minecraft.mouseHandler.xpos(), (int) minecraft.mouseHandler.ypos(),
                x, y, followCursor, true);
    }

    @Override
    public void drawOBJ(GuiGraphicsExtractor graphics, String Identifier, List<String> visibleMeshes, Map<String, Identifier> materialTextures, int lightMap, int overlay) {
        if (Identifier == null || Identifier.isEmpty()) { return; }
        ensureScriptPose(graphics);
        Matrix4f transform = guiBaseMatrix(graphics).mul(scriptPoses.peek());
        ParameterizedModel model = ModelBuffer.getParameterizedModel(net.minecraft.resources.Identifier.parse(Identifier), visibleMeshes, materialTextures, false, 0);
        // 不再直接提交 交给排序缓冲按整帧收集 同贴图同管线的所有模型四元组统一按视深排序后一次提交
        scriptRender.submitObj(graphics, model, transform,
                ValueUtil.correctInt(lightMap, 0, LightCoordsUtil.FULL_BRIGHT),
                ValueUtil.correctInt(overlay, 0, OverlayTexture.NO_OVERLAY),
                modulateColor(0xFFFFFFFF), blend);
    }

    private void ensureScriptPose(GuiGraphicsExtractor graphics) {
        // 每帧的图形对象是新的 旧脚本若漏掉 popPose 不能把栈带进下一帧
        if (poseGraphics != graphics) {
            poseGraphics = graphics;
            poseBase = new Matrix3x2f(graphics.pose());
            scriptPoses.clear();
            scriptPoses.push(new Matrix4f());
        }
    }

    private void syncPose(GuiGraphicsExtractor graphics) {
        Matrix4f matrix = scriptPoses.peek();
        // 二维图元在 z=0 平面 取完整三维矩阵的第 0、1 列和位移列就是旧版投影后的效果
        Matrix3x2f projected = new Matrix3x2f(matrix.m00(), matrix.m01(), matrix.m10(), matrix.m11(), matrix.m30(), matrix.m31());
        graphics.pose().set(poseBase).mul(projected);
    }

    private Matrix4f guiBaseMatrix(GuiGraphicsExtractor graphics) {
        Matrix3x2f saved = new Matrix3x2f(graphics.pose());
        graphics.pose().set(poseBase);
        try {
            return ModelBuffer.guiMatrix(graphics);
        } finally {
            graphics.pose().set(saved);
        }
    }

    private static float clampColor(float value) {
        if (value < 0.0F) { return 0.0F; }
        if (value > 1.0F) { return 1.0F; }
        return value;
    }

    private int modulateColor(int argb) {
        // 旧版 setShaderColor 是乘到片段输出上的 这里在提交顶点前乘进每个通道
        int a = modulateChannel(argb >>> 24, colorAlpha);
        int r = modulateChannel(argb >>> 16, colorRed);
        int g = modulateChannel(argb >>> 8, colorGreen);
        int b = modulateChannel(argb, colorBlue);
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static int modulateChannel(int channel, float factor) {
        return Mth.clamp(Mth.ceil((channel & 0xFF) * factor), 0, 255);
    }

}
