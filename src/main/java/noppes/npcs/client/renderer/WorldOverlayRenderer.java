package noppes.npcs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.schematics.SchematicWrapper;
import noppes.npcs.shared.common.util.LogWriter;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 26.1 方块模型预览走即时缓冲 叠加层在 AfterLevel 后直接提交 与旧版 AfterTranslucentBlocks 时机接近
 * 只有必须由 SubmitNodeCollector 处理的特殊模型 方块实体附加外观留在提交阶段。
 */
public final class WorldOverlayRenderer {

    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    // 旧建筑预览用 0.5 透明度便于透过预览看到真实世界
    private static final int PREVIEW_ALPHA = 0x80;

    private WorldOverlayRenderer() {
    }

    public static void lineBox(VertexConsumer consumer, Matrix4f matrix, AABB box, float red, float green, float blue, float alpha) {
        edge(consumer, matrix, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ, red, green, blue, alpha);
        edge(consumer, matrix, box.maxX, box.minY, box.minZ, box.maxX, box.minY, box.maxZ, red, green, blue, alpha);
        edge(consumer, matrix, box.maxX, box.minY, box.maxZ, box.minX, box.minY, box.maxZ, red, green, blue, alpha);
        edge(consumer, matrix, box.minX, box.minY, box.maxZ, box.minX, box.minY, box.minZ, red, green, blue, alpha);
        edge(consumer, matrix, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ, red, green, blue, alpha);
        edge(consumer, matrix, box.maxX, box.maxY, box.minZ, box.maxX, box.maxY, box.maxZ, red, green, blue, alpha);
        edge(consumer, matrix, box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ, red, green, blue, alpha);
        edge(consumer, matrix, box.minX, box.maxY, box.maxZ, box.minX, box.maxY, box.minZ, red, green, blue, alpha);
        edge(consumer, matrix, box.minX, box.minY, box.minZ, box.minX, box.maxY, box.minZ, red, green, blue, alpha);
        edge(consumer, matrix, box.maxX, box.minY, box.minZ, box.maxX, box.maxY, box.minZ, red, green, blue, alpha);
        edge(consumer, matrix, box.maxX, box.minY, box.maxZ, box.maxX, box.maxY, box.maxZ, red, green, blue, alpha);
        edge(consumer, matrix, box.minX, box.minY, box.maxZ, box.minX, box.maxY, box.maxZ, red, green, blue, alpha);
    }

    private static void edge(VertexConsumer consumer, Matrix4f matrix, double x0, double y0, double z0, double x1, double y1, double z1,
                             float red, float green, float blue, float alpha) {
        float nx = (float) (x1 - x0);
        float ny = (float) (y1 - y0);
        float nz = (float) (z1 - z0);
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1.0E-6f) {
            nx /= length;
            ny /= length;
            nz /= length;
        }
        consumer.addVertex(matrix, (float) x0, (float) y0, (float) z0).setColor(red, green, blue, alpha).setNormal(nx, ny, nz).setLineWidth(1.0F);
        consumer.addVertex(matrix, (float) x1, (float) y1, (float) z1).setColor(red, green, blue, alpha).setNormal(nx, ny, nz).setLineWidth(1.0F);
    }

    public static void renderFilledBox(VertexConsumer consumer, Matrix4f matrix4f, AABB aabb,
                                       boolean addFromInside, float red, float green, float blue, float alpha) {
        float minX = (float) aabb.minX;
        float minY = (float) aabb.minY;
        float minZ = (float) aabb.minZ;
        float maxX = (float) aabb.maxX;
        float maxY = (float) aabb.maxY;
        float maxZ = (float) aabb.maxZ;

        consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, maxY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, maxY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, maxY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, maxY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, minY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, maxY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, maxY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, minX, maxY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);

        if (addFromInside) {
            consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, maxY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, maxY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, maxY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, minY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, minY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, maxY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, minY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, minY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, minY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, minY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, maxY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, maxY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, minX, maxY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
            consumer.addVertex(matrix4f, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        }
    }

    /**
     * 在 AfterLevel 用即时缓冲绘制蓝图基础方块 流体与边框。
     * anchor 是蓝图原点在世界里的实际位置 用来取所在群系色和方块实体坐标。
     */
    public static void renderSchem(PoseStack matrixStack, MultiBufferSource bufferSource, float partialTick,
                                   SchematicWrapper schem, int rotation, double x, double y, double z, BlockPos anchor) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || schem == null) {
            return;
        }
        matrixStack.pushPose();
        matrixStack.translate(x, y, z);
        BlockPos bound = rotation % 2 == 0
                ? new BlockPos(schem.schema.getWidth(), schem.schema.getHeight(), schem.schema.getLength())
                : new BlockPos(schem.schema.getLength(), schem.schema.getHeight(), schem.schema.getWidth());
        lineBox(bufferSource.getBuffer(RenderTypes.lines()), matrixStack.last().pose(), new AABB(0.0d, 0.0d, 0.0d, bound.getX(), bound.getY(), bound.getZ()), 1.0f, 0.0f, 0.0f, 1.0f);
        boolean pressedCtrl = mc.player != null && PlayerData.get(mc.player).overlay.isPressedCtrl();
        try {
            for (int i = 0, j = 0; i < schem.size && (pressedCtrl || j < 25000); ++i) {
                BlockState state = schem.schema.getBlockState(i);
                if (state.getRenderShape() != RenderShape.INVISIBLE) {
                    int posX = i % schem.schema.getWidth();
                    int posZ = (i - posX) / schem.schema.getWidth() % schem.schema.getLength();
                    int posY = ((i - posX) / schem.schema.getWidth() - posZ) / schem.schema.getLength();
                    BlockPos pos = schem.rotatePos(posX, posY, posZ, rotation);
                    matrixStack.pushPose();
                    matrixStack.translate(pos.getX(), pos.getY(), pos.getZ());
                    state = SchematicWrapper.rotationState(state, rotation);
                    try {
                        renderPreviewBlockBaseAndHalf(mc.level, state, pos, matrixStack, bufferSource, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, anchor.offset(pos));
                    } catch (Exception e) {
                        LogWriter.error(e);
                    }
                    matrixStack.popPose();
                    j++;
                    // 共享即时缓冲只有 768KB 大蓝图写满会抛异常 分批提交
                    if (bufferSource instanceof MultiBufferSource.BufferSource immediateSource && (j & 31) == 0) {
                        immediateSource.endBatch();
                    }
                }
            }
        } catch (Exception e) {
            LogWriter.error("Error preview builder block", e);
        }
        matrixStack.popPose();
    }

    /**
     * 只提交必须走 SubmitNodeCollector 的预览附加外观：告示牌文字 箱子 床 横幅等方块实体渲染器 以及拿不到渲染器时的特殊模型兜底。
     */
    public static void submitSchemExtras(PoseStack matrixStack, SubmitNodeCollector collector, CameraRenderState camera, float partialTick,
                                         SchematicWrapper schem, int rotation, double x, double y, double z, BlockPos anchor) {
        Minecraft mc = Minecraft.getInstance();
        if (collector == null || camera == null || mc.level == null || schem == null) {
            return;
        }
        Map<BlockPos, CompoundTag> tiles = collectTiles(schem);
        matrixStack.pushPose();
        matrixStack.translate(x, y, z);
        boolean pressedCtrl = mc.player != null && PlayerData.get(mc.player).overlay.isPressedCtrl();
        try {
            for (int i = 0, j = 0; i < schem.size && (pressedCtrl || j < 25000); ++i) {
                BlockState state = schem.schema.getBlockState(i);
                if (state.getRenderShape() != RenderShape.INVISIBLE) {
                    // 特殊模型只挂在方块实体方块上 普通方块没必要再解析一遍模型
                    if (state.hasBlockEntity()) {
                        int posX = i % schem.schema.getWidth();
                        int posZ = (i - posX) / schem.schema.getWidth() % schem.schema.getLength();
                        int posY = ((i - posX) / schem.schema.getWidth() - posZ) / schem.schema.getLength();
                        BlockPos pos = schem.rotatePos(posX, posY, posZ, rotation);
                        matrixStack.pushPose();
                        matrixStack.translate(pos.getX(), pos.getY(), pos.getZ());
                        state = SchematicWrapper.rotationState(state, rotation);
                        try {
                            CompoundTag tag = tiles.get(new BlockPos(posX, posY, posZ));
                            boolean rendered = PreviewBlockEntityRenderer.submit(mc.level, tag, state, anchor.offset(pos), matrixStack, collector, camera, partialTick, LightCoordsUtil.FULL_BRIGHT);
                            if (!rendered) {
                                submitSpecialModel(state, matrixStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                            }
                        } catch (Exception e) {
                            LogWriter.error(e);
                        }
                        matrixStack.popPose();
                    }
                    j++;
                }
            }
        } catch (Exception e) {
            LogWriter.error("Error preview builder block entity", e);
        }
        matrixStack.popPose();
    }

    private static Map<BlockPos, CompoundTag> collectTiles(SchematicWrapper schem) {
        Map<BlockPos, CompoundTag> tiles = new HashMap<>();
        int count = schem.schema.getBlockEntityDimensions();
        for (int i = 0; i < count; i++) {
            CompoundTag tag = schem.schema.getBlockEntity(i);
            if (tag == null || tag.isEmpty()) {
                continue;
            }
            // 不经过 SchematicWrapper.getBlockEntity 它在只有高层有方块实体时会按层数误判查不到
            tiles.put(new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0)), tag);
        }
        return tiles;
    }

    public static void renderPreviewBlock(Level level, BlockState state, BlockPos pos, PoseStack poseStack, MultiBufferSource buffer,
                                          SubmitNodeCollector collector, int light, int overlay) {
        if (level == null) {
            return;
        }
        renderPreviewBlockBaseAndHalf(level, state, pos, poseStack, buffer, light, overlay, pos);
        if (collector != null) {
            submitSpecialModel(state, poseStack, collector, light, overlay);
        }
    }

    private static void renderPreviewBlockBaseAndHalf(Level level, BlockState state, BlockPos pos, PoseStack poseStack, MultiBufferSource buffer,
                                                      int light, int overlay, BlockPos anchor) {
        renderPreviewBlockBase(level, state, poseStack, buffer, light, overlay, anchor);
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            DoubleBlockHalf half = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
            BlockPos otherPos = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(otherPos);
            if (!otherState.is(state.getBlock()) || !otherState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                otherState = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                        half == DoubleBlockHalf.LOWER ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
            }
            Vec3 offset = Vec3.atLowerCornerOf(otherPos.subtract(pos));
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            renderPreviewBlockBase(level, otherState, poseStack, buffer, light, overlay, anchor.offset(otherPos.subtract(pos)));
            poseStack.popPose();
        } else if (state.getBlock() instanceof BedBlock && state.hasProperty(BedBlock.PART)) {
            BedPart part = state.getValue(BedBlock.PART);
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos otherPos = part == BedPart.FOOT ? pos.relative(facing) : pos.relative(facing.getOpposite());
            BlockState otherState = level.getBlockState(otherPos);
            if (!otherState.is(state.getBlock()) || !otherState.hasProperty(BedBlock.PART)) {
                otherState = state.setValue(BedBlock.PART, part == BedPart.FOOT ? BedPart.HEAD : BedPart.FOOT);
            }
            Vec3 offset = Vec3.atLowerCornerOf(otherPos.subtract(pos));
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            renderPreviewBlockBase(level, otherState, poseStack, buffer, light, overlay, anchor.offset(otherPos.subtract(pos)));
            poseStack.popPose();
        }
    }

    private static void renderPreviewBlockBase(Level level, BlockState state, PoseStack poseStack, MultiBufferSource buffer,
                                               int light, int overlay, BlockPos anchor) {
        if (!state.getFluidState().isEmpty()) {
            recordFluid(level, state, poseStack, buffer, anchor);
            return;
        }
        PreviewModelState modelState = new PreviewModelState();
        Minecraft.getInstance().getBlockModelResolver().update(modelState, state, BLOCK_DISPLAY_CONTEXT);
        List<BlockStateModelPart> parts = modelState.parts;
        if (parts != null && !parts.isEmpty()) {
            boolean pushed = false;
            if (modelState.transformation != null) {
                poseStack.pushPose();
                poseStack.mulPose(modelState.transformation);
                pushed = true;
            }
            int[] tints = previewTints(level, state, modelState, anchor);
            VertexConsumer consumer = buffer.getBuffer(Sheets.translucentBlockSheet());
            QuadInstance instance = new QuadInstance();
            instance.setLightCoords(light);
            instance.setOverlayCoords(overlay);
            PoseStack.Pose pose = poseStack.last();
            for (BlockStateModelPart part : parts) {
                for (Direction direction : Direction.values()) {
                    for (BakedQuad quad : part.getQuads(direction)) {
                        putPreviewQuad(consumer, pose, quad, instance, tints);
                    }
                }
                for (BakedQuad quad : part.getQuads(null)) {
                    putPreviewQuad(consumer, pose, quad, instance, tints);
                }
            }
            if (pushed) {
                poseStack.popPose();
            }
        }
    }

    private static int[] previewTints(Level level, BlockState state, PreviewModelState modelState, BlockPos anchor) {
        int[] tints = modelState.tintLayers().toIntArray();
        List<BlockTintSource> sources = Minecraft.getInstance().getBlockColors().getTintSources(state);
        if (sources.isEmpty() || sources.size() != tints.length) {
            // 自定义模型的染色层和方块染色源对不上时保留解析器给的默认值
            return tints;
        }
        PreviewFluidGetter getter = new PreviewFluidGetter(state, state.getFluidState(), level, anchor);
        for (int i = 0; i < tints.length; i++) {
            try {
                tints[i] = sources.get(i).colorInWorld(state, getter, anchor);
            } catch (Exception ignored) {
                // 模组染色源可能引用没注册的解析器 取不到就保留解析器给的默认色
            }
        }
        return tints;
    }

    private static void putPreviewQuad(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, QuadInstance instance, int[] tints) {
        int tintIndex = quad.materialInfo().tintIndex();
        int tint = tintIndex >= 0 && tintIndex < tints.length ? tints[tintIndex] : -1;
        // 只给预览加透明度 方块自身染色保留原 alpha 以外的 RGB
        instance.setColor((tint & 0x00FFFFFF) | (PREVIEW_ALPHA << 24));
        consumer.putBakedQuad(pose, quad, instance);
    }

    private static void submitSpecialModel(BlockState state, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay) {
        PreviewModelState modelState = new PreviewModelState();
        Minecraft.getInstance().getBlockModelResolver().update(modelState, state, BLOCK_DISPLAY_CONTEXT);
        submitSpecial(modelState, poseStack, collector, light, overlay);
    }

    private static void submitSpecial(PreviewModelState state, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay) {
        if (state.specialRenderer == null || collector == null) {
            return;
        }
        poseStack.pushPose();
        if (state.specialTransformation != null) {
            poseStack.mulPose(state.specialTransformation);
        }
        ((SpecialModelRenderer<Object>) state.specialRenderer).submit(null, poseStack, collector, light, overlay, false, 0);
        poseStack.popPose();
    }

    private static void recordFluid(Level level, BlockState state, PoseStack poseStack, MultiBufferSource buffer, BlockPos anchor) {
        FluidState fluidState = state.getFluidState();
        FluidRenderer renderer = new FluidRenderer(Minecraft.getInstance().getModelManager().getFluidStateModelSet());
        PreviewFluidGetter getter = new PreviewFluidGetter(state, fluidState, level, anchor);
        Matrix4fc pose = poseStack.last().pose();
        FluidRenderer.Output output = layer -> new PoseConsumer(buffer.getBuffer(Sheets.translucentBlockSheet()), pose);
        renderer.tesselate(getter, BlockPos.ZERO, output, state, fluidState);
    }

    public static void texturedQuad(VertexConsumer consumer, Matrix4f matrix,
                                    float x0, float y0, float z0, float u0, float v0,
                                    float x1, float y1, float z1, float u1, float v1,
                                    float x2, float y2, float z2, float u2, float v2,
                                    float x3, float y3, float z3, float u3, float v3,
                                    float red, float green, float blue, float alpha) {
        vertex(consumer, matrix, x0, y0, z0, u0, v0, red, green, blue, alpha);
        vertex(consumer, matrix, x1, y1, z1, u1, v1, red, green, blue, alpha);
        vertex(consumer, matrix, x2, y2, z2, u2, v2, red, green, blue, alpha);
        vertex(consumer, matrix, x3, y3, z3, u3, v3, red, green, blue, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z, float u, float v,
                               float red, float green, float blue, float alpha) {
        consumer.addVertex(matrix, x, y, z).setColor(red, green, blue, alpha).setUv(u, v).setNormal(0.0f, 0.0f, 1.0f);
    }

    private static final class PreviewModelState extends BlockModelRenderState {
        private List<BlockStateModelPart> parts;
        private Matrix4fc transformation;
        private SpecialModelRenderer<?> specialRenderer;
        private Matrix4fc specialTransformation;

        @Override
        public List<BlockStateModelPart> setupModel(Matrix4fc transformation, boolean hasTranslucency) {
            this.transformation = transformation;
            this.parts = super.setupModel(transformation, hasTranslucency);
            return this.parts;
        }

        @Override
        public <T> void setupSpecialModel(SpecialModelRenderer<T> renderer, Matrix4fc transformation) {
            this.specialRenderer = renderer;
            this.specialTransformation = transformation;
            super.setupSpecialModel(renderer, transformation);
        }
    }

    private static final class PreviewFluidGetter implements BlockAndTintGetter {
        private final BlockState centerState;
        private final FluidState centerFluid;
        private final Level level;
        private final BlockPos tintPos;

        private PreviewFluidGetter(BlockState centerState, FluidState centerFluid, Level level, BlockPos anchor) {
            this.centerState = centerState;
            this.centerFluid = centerFluid;
            this.level = level;
            // 旧版拿蓝图局部坐标去真实世界取群系 常常落到世界原点附近 这里改成预览实际摆放位置
            int y = Math.max(level.getMinY(), Math.min(level.getMaxY(), anchor.getY()));
            this.tintPos = new BlockPos(anchor.getX(), y, anchor.getZ());
        }

        @Override
        public CardinalLighting cardinalLighting() {
            return CardinalLighting.DEFAULT;
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return LevelLightEngine.EMPTY;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver color) {
            // 流体渲染固定传 BlockPos.ZERO 方块染色传预览格坐标 统一用预览位置
            return level instanceof ClientLevel clientLevel ? clientLevel.getBlockTint(tintPos, color) : -1;
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return pos.equals(BlockPos.ZERO) ? centerState : Blocks.AIR.defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return pos.equals(BlockPos.ZERO) ? centerFluid : Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinY() {
            return level.getMinY();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return 15;
        }

        @Override
        public int getRawBrightness(BlockPos pos, int darkening) {
            return 15;
        }
    }

    private static final class PoseConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final Matrix4fc pose;
        private final Matrix3f normalMatrix;

        private PoseConsumer(VertexConsumer delegate, Matrix4fc pose) {
            this.delegate = delegate;
            this.pose = pose;
            this.normalMatrix = new Matrix3f(pose).invert().transpose();
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            Vector3f point = pose.transformPosition(x, y, z, new Vector3f());
            delegate.addVertex(point.x, point.y, point.z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            delegate.setColor(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            delegate.setColor(color);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            Vector3f normal = normalMatrix.transform(x, y, z, new Vector3f());
            delegate.setNormal(normal.x, normal.y, normal.z);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            delegate.setLineWidth(width);
            return this;
        }
    }
}
