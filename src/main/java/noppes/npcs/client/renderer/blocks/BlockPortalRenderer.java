package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.blocks.custom.CustomBlockPortal;
import noppes.npcs.blocks.custom.tiles.CustomTileEntityPortal;
import noppes.npcs.client.compat.PortalShaderCompat;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public class BlockPortalRenderer<T extends CustomTileEntityPortal> extends BlockRendererInterface<T, BlockPortalRenderer.PortalRenderState> {

    protected static final Map<String, RenderType> cash = new HashMap<>();

    public static class PortalRenderState extends BlockEntityRenderState {
        public RenderType renderType;
        public float alpha;
        public final Set<Direction> facesToShow = EnumSet.noneOf(Direction.class);
    }

    public BlockPortalRenderer(BlockEntityRendererProvider.Context dispatcher) {
        super(dispatcher);
    }

    @Override
    public PortalRenderState createRenderState() { return new PortalRenderState(); }

    @Override
    public void extractRenderState(T te, PortalRenderState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(te, state, breakProgress);
        state.facesToShow.clear();
        state.renderType = null;
        state.alpha = 1.0f;
        if (te.getBlockState().getBlock() instanceof CustomBlockPortal portal) {
            state.renderType = getRenderType(portal.getCustomName(), te.getSkyTexture(), te.getPortalTexture());
            state.alpha = te.getAlpha();
            for (Direction direction : Direction.values()) {
                if (te.shouldRenderFace(direction)) { state.facesToShow.add(direction); }
            }
        }
    }

    @Override
    public void submit(@Nonnull PortalRenderState state, @Nonnull PoseStack pose, @Nonnull SubmitNodeCollector collector, @Nonnull CameraRenderState camera) {
        if (state.renderType == null || state.facesToShow.isEmpty()) { return; }
        collector.submitCustomGeometry(pose, state.renderType, (submittedPose, consumer) -> {
            Matrix4f matrix = submittedPose.pose();
            for (Direction direction : state.facesToShow) {
                renderFace(matrix, consumer, direction, state.alpha, state.lightCoords, OverlayTexture.NO_OVERLAY);
            }
        });
    }

    protected void renderFace(Matrix4f matrix, VertexConsumer consumer, Direction face, float alpha, int light, int overlay) {
        switch (face) {
            case SOUTH -> {
                vertex(consumer, matrix, 0.0f, 0.0f, 0.75F, 1.0f, 1.0f, 1.0f, alpha, 0, 0, light, overlay);
                vertex(consumer, matrix, 1.0F, 0.0f, 0.75F, 1.0f, 1.0f, 1.0f, alpha, 1, 0, light, overlay);
                vertex(consumer, matrix, 1.0F, 1.0F, 0.75F, 1.0f, 1.0f, 1.0f, alpha, 1, 1, light, overlay);
                vertex(consumer, matrix, 0.0f, 1.0F, 0.75F, 1.0f, 1.0f, 1.0f, alpha, 0, 1, light, overlay);
            }
            case NORTH -> {
                vertex(consumer, matrix, 0.0f, 1.0F, 0.375F, 1.0f, 1.0f, 1.0f, alpha, 0, 1, light, overlay);
                vertex(consumer, matrix, 1.0F, 1.0F, 0.375F, 1.0f, 1.0f, 1.0f, alpha, 1, 1, light, overlay);
                vertex(consumer, matrix, 1.0F, 0.0f, 0.375F, 1.0f, 1.0f, 1.0f, alpha, 1, 0, light, overlay);
                vertex(consumer, matrix, 0.0f, 0.0f, 0.375F, 1.0f, 1.0f, 1.0f, alpha, 0, 0, light, overlay);
            }
            case EAST -> {
                vertex(consumer, matrix, 0.75F, 1.0F, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 0, 0, light, overlay);
                vertex(consumer, matrix, 0.75F, 1.0F, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 1, 0, light, overlay);
                vertex(consumer, matrix, 0.75F, 0.0f, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 1, 1, light, overlay);
                vertex(consumer, matrix, 0.75F, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 0, 1, light, overlay);
            }
            case WEST -> {
                vertex(consumer, matrix, 0.375F, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 0, 1, light, overlay);
                vertex(consumer, matrix, 0.375F, 0.0f, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 1, 1, light, overlay);
                vertex(consumer, matrix, 0.375F, 1.0F, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 1, 0, light, overlay);
                vertex(consumer, matrix, 0.375F, 1.0F, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 0, 0, light, overlay);
            }
            case UP -> {
                vertex(consumer, matrix, 0.0f, 0.75F, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 0, 1, light, overlay);
                vertex(consumer, matrix, 1.0F, 0.75F, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 1, 1, light, overlay);
                vertex(consumer, matrix, 1.0F, 0.75F, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 1, 0, light, overlay);
                vertex(consumer, matrix, 0.0f, 0.75F, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 0, 0, light, overlay);
            }
            case DOWN -> {
                vertex(consumer, matrix, 0.0f, 0.375F, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 0, 0, light, overlay);
                vertex(consumer, matrix, 1.0F, 0.375F, 0.0f, 1.0f, 1.0f, 1.0f, alpha, 1, 0, light, overlay);
                vertex(consumer, matrix, 1.0F, 0.375F, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 1, 1, light, overlay);
                vertex(consumer, matrix, 0.0f, 0.375F, 1.0F, 1.0f, 1.0f, 1.0f, alpha, 0, 1, light, overlay);
            }
        }
    }

    // 旧模板顶点声明 Color/UV0/UV2 格式不包含的元素由 VertexConsumer 静默忽略
    public static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z,
                              float r, float g, float b, float a, int u, int v,
                              int light, int overlay) {
        consumer.addVertex(matrix, x, y, z).setColor(r, g, b, a).setUv(u, v).setUv2(light, overlay);
    }

    public static RenderType getRenderType(String name, Identifier sky, Identifier portal) {
        String key = name + "_" + sky + "_" + portal;
        return cash.computeIfAbsent(key, k -> {
            RenderPipeline pipeline = PortalShaderCompat.pipelineFor(name);
            // 正式管线在首次绘制时懒编译 单份旧着色器失败时保留原版末地传送门管线配自定义贴图
            if (pipeline == null) { pipeline = RenderPipelines.END_PORTAL; }
            return RenderType.create("custom_portal_" + name,
                    RenderSetup.builder(pipeline)
                            .withTexture("Sampler0", sky)
                            .withTexture("Sampler1", portal)
                            .createRenderSetup());
        });
    }

}
