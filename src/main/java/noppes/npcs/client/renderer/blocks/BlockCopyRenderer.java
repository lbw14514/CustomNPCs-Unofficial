package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomBlocks;
import noppes.npcs.blocks.tiles.TileCopy;
import noppes.npcs.schematics.Schematic;

public class BlockCopyRenderer extends BlockRendererInterface<TileCopy, BlockCopyRenderer.CopyRenderState>{

	// 2026-12-19 首次资源重载时物品组件尚未绑定 静态初始化 ItemStack 会抛 Components not bound yet 改为首次渲染时创建
	private static ItemStack item;
	public static Schematic schematic = null;
	public static BlockPos pos = null;
    private final ItemModelResolver itemModelResolver;

    public static class CopyRenderState extends BlockEntityRenderState {
        public int width;
        public int height;
        public int length;
        public final ItemStackRenderState item = new ItemStackRenderState();
    }

    public BlockCopyRenderer(BlockEntityRendererProvider.Context dispatcher) {
        super(dispatcher);
        itemModelResolver = dispatcher.itemModelResolver();
    }

    @Override
    public CopyRenderState createRenderState() { return new CopyRenderState(); }

    @Override
    public void extractRenderState(TileCopy tile, CopyRenderState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(tile, state, breakProgress);
        state.width = tile.width;
        state.height = tile.height;
        state.length = tile.length;
        if (item == null) { item = new ItemStack(CustomBlocks.copy_item); }
        itemModelResolver.updateForTopItem(state.item, item, ItemDisplayContext.NONE, tile.getLevel(), null, 0);
    }

    @Override
    public void submit(CopyRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.001F, 0.001F, 0.001F);
        submitLineBox(collector, poseStack, 0.0F, 0.0F, 0.0F,
                state.width, state.height, state.length, 0xFFFF0000, 1.0F);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180));
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
