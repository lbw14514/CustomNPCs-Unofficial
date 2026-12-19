package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.blocks.BlockCarpentryBench;
import noppes.npcs.blocks.tiles.TileBlockAnvil;
import noppes.npcs.client.model.blocks.ModelCarpentryBench;

public class BlockCarpentryBenchRenderer implements BlockEntityRenderer<TileBlockAnvil, BlockCarpentryBenchRenderer.CarpentryRenderState> {

	private final ModelCarpentryBench model = new ModelCarpentryBench();
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("customnpcs", "textures/models/carpentrybench.png");
	private static final RenderType type = RenderTypes.entityCutout(TEXTURE);

    public static class CarpentryRenderState extends BlockEntityRenderState {
        public int rotation;
    }

	public BlockCarpentryBenchRenderer(BlockEntityRendererProvider.Context dispatcher) {
		
	}

    @Override
    public CarpentryRenderState createRenderState() { return new CarpentryRenderState(); }

    @Override
    public void extractRenderState(TileBlockAnvil te, CarpentryRenderState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(te, state, breakProgress);
        state.rotation = te.getBlockState().getValueOrElse(BlockCarpentryBench.ROTATION, 0);
    }

    @Override
    public void submit(CarpentryRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.4F, 0.5F);
        poseStack.scale(0.95F, 0.95F, 0.95F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180));
        poseStack.mulPose(Axis.YP.rotationDegrees(90 * state.rotation));
        // 26.1 状态提交用自定义几何回调 把冻结的矩阵交给仍在迁移中的旧 NopModelPart 模型
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(pose);
            model.renderToBuffer(local, buffer, state.lightCoords, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        });
        poseStack.popPose();
    }
}
