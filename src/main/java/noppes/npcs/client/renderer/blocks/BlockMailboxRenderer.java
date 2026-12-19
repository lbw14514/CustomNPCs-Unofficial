package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomNpcs;
import noppes.npcs.blocks.BlockMailbox;
import noppes.npcs.blocks.tiles.TileMailbox;
import noppes.npcs.client.model.blocks.ModelMailboxUS;
import noppes.npcs.client.model.blocks.ModelMailboxWow;

public class BlockMailboxRenderer<T extends TileMailbox> implements BlockEntityRenderer<T, BlockMailboxRenderer.MailboxRenderState> {

	private final ModelMailboxUS model = new ModelMailboxUS();
	private final ModelMailboxWow model2 = new ModelMailboxWow();
	private static final RenderType type1 = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/models/mailbox1.png"));
	private static final RenderType type2 = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/models/mailbox2.png"));
	private static final RenderType type3 = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/models/mailbox3.png"));

    public static class MailboxRenderState extends BlockEntityRenderState {
        public int modelType;
        public int rotation;
    }

	public BlockMailboxRenderer(Context ignoredDispatcher) { }

    @Override
    public MailboxRenderState createRenderState() { return new MailboxRenderState(); }

    @Override
    public void extractRenderState(T te, MailboxRenderState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(te, state, breakProgress);
        state.modelType = te.getModel();
        state.rotation = te.getBlockState().getValueOrElse(BlockMailbox.ROTATION, 0) | 0x4;
    }

    @Override
    public void submit(MailboxRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F * state.rotation));
        switch (state.modelType) {
            case 1 -> submitWow(poseStack, collector, type2, state.lightCoords);
            case 2 -> submitWow(poseStack, collector, type3, state.lightCoords);
            default -> submitUS(poseStack, collector, type1, state.lightCoords);
        }
        poseStack.popPose();
    }

    // 26.1 状态提交用自定义几何回调 把冻结的矩阵交给仍在迁移中的旧 NopModelPart 模型
    private void submitUS(PoseStack poseStack, SubmitNodeCollector collector, RenderType renderType, int light) {
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(pose);
            model.renderToBuffer(local, buffer, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        });
    }

    private void submitWow(PoseStack poseStack, SubmitNodeCollector collector, RenderType renderType, int light) {
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(pose);
            model2.renderToBuffer(local, buffer, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        });
    }

}
