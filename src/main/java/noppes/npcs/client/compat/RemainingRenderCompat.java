package noppes.npcs.client.compat;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.schematics.SchematicWrapper;
import org.joml.Matrix4f;

// 26.1 GUI 只能提交延迟图元 蓝图等旧立即三维预览在这里换算成逐方块模型状态
public final class RemainingRenderCompat {

    // 每帧逐方块解析模型 大蓝图全量提交会卡住界面 预览只画前 6000 个可见方块
    private static final int SCHEMATIC_PREVIEW_LIMIT = 6000;

    private RemainingRenderCompat() {
    }

    public static void renderSchematic(GuiGraphicsExtractor graphics, SchematicWrapper wrapper, float guiLeft, float guiTop,
                                       float imageWidth, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || wrapper == null) { return; }
        int width = wrapper.schema.getWidth();
        int length = wrapper.schema.getLength();
        int height = wrapper.schema.getHeight();
        if (width <= 0 || length <= 0 || height <= 0) { return; }
        float spanW = (width + length) * (float)Math.cos(Math.toRadians(30));
        float spanH = (width + length) * (float)Math.sin(Math.toRadians(30)) + height;
        float scale = 84.0F / Math.max(spanW, spanH);
        // 沿用旧预览的平移旋转顺序 只是把后段三维矩阵换成提交节点可用的屏幕矩阵
        Matrix4f transform = new Matrix4f(ModelBuffer.guiMatrix(graphics));
        transform.translate(guiLeft + imageWidth, guiTop + 26.0F, 0.0F);
        transform.translate(42.0F - (width / 2.0F) * scale, 41.0F + (height / 2.0F) * scale, 150.0F);
        transform.scale(scale, -scale, -scale);
        transform.translate(width / 2.0F, height / 2.0F, length / 2.0F);
        float angle = (minecraft.level.getGameTime() % 360.0F) * 2.0F;
        transform.rotate(Axis.XP.rotationDegrees(30.0F));
        transform.rotate(Axis.YP.rotationDegrees(angle));
        transform.translate(-width / 2.0F, -height / 2.0F, -length / 2.0F);
        BlockPos tintPos = minecraft.player != null ? minecraft.player.blockPosition() : BlockPos.ZERO;
        int drawn = 0;
        for (int i = 0; i < wrapper.size && drawn < SCHEMATIC_PREVIEW_LIMIT; ++i) {
            BlockState state = wrapper.schema.getBlockState(i);
            if (state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE) { continue; }
            int x = i % width;
            int z = (i - x) / width % length;
            int y = ((i - x) / width - z) / length;
            Matrix4f blockTransform = new Matrix4f(transform).translate(x, y, z);
            if (GuiPreview3DCompat.renderBlockPreview(graphics, state, tintPos, blockTransform,
                    LightCoordsUtil.FULL_BRIGHT, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)) {
                ++drawn;
            }
        }
    }
}
