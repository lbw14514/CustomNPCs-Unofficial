package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomItems;
import noppes.npcs.blocks.tiles.TileDoor;

public class BlockDoorRenderer extends BlockRendererInterface<TileDoor, BlockDoorRenderer.DoorRenderState> {

    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    private final BlockModelResolver blockModelResolver;

    public static class DoorRenderState extends BlockEntityRenderState {
        public boolean ready;
        public final BlockModelRenderState model = new BlockModelRenderState();
    }

    public BlockDoorRenderer(BlockEntityRendererProvider.Context dispatcher) {
        super(dispatcher);
        blockModelResolver = dispatcher.blockModelResolver();
    }

    @Override
    public DoorRenderState createRenderState() { return new DoorRenderState(); }

    @Override
    public void extractRenderState(TileDoor tile, DoorRenderState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(tile, state, breakProgress);
        state.model.clear();
        state.ready = false;
        Level level = tile.getLevel();
        if (level == null) { return; }
        BlockState original = level.getBlockState(tile.getBlockPos());
        if (!(original.getBlock() instanceof DoorBlock)) { return; }

        BlockPos lowerPos = tile.getBlockPos();
        if (original.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) { lowerPos = tile.getBlockPos().below(); }
        TileDoor lowerTile = level.getBlockEntity(lowerPos) instanceof TileDoor door ? door : null;
        TileDoor upperTile = level.getBlockEntity(lowerPos.above()) instanceof TileDoor door ? door : null;
        if (lowerTile == null || upperTile == null) { return; }

        BlockState lowerState = lowerTile.getBlockState();
        BlockState upperState = upperTile.getBlockState();
        Block block = lowerTile.blockModel;
        if (overrideModel()) { block = CustomBlocks.scripted_door; }
        if (!(block instanceof DoorBlock)) { block = CustomBlocks.scripted_door; }

        BlockState renderedState = block.defaultBlockState();
        renderedState = renderedState.setValue(DoorBlock.HALF, original.getValue(DoorBlock.HALF));
        renderedState = renderedState.setValue(DoorBlock.FACING, lowerState.getValue(DoorBlock.FACING));
        renderedState = renderedState.setValue(DoorBlock.OPEN, lowerState.getValue(DoorBlock.OPEN));
        renderedState = renderedState.setValue(DoorBlock.HINGE, upperState.getValue(DoorBlock.HINGE));
        renderedState = renderedState.setValue(DoorBlock.POWERED, upperState.getValue(DoorBlock.POWERED));
        blockModelResolver.update(state.model, renderedState, BLOCK_DISPLAY_CONTEXT);
        state.ready = true;
    }

    @Override
    public void submit(DoorRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.ready) { return; }
        state.model.submitMultiLayer(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
    }

    private boolean overrideModel() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) { return false; }
        ItemStack held = player.getMainHandItem();
        return held.getItem() == CustomItems.wand || held.getItem() == CustomItems.scripter || held.getItem() == CustomBlocks.scripted_door_item;
    }
}
