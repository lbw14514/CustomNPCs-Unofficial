package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomItems;
import noppes.npcs.api.ILayerBlockModel;
import noppes.npcs.api.block.ITextPlane;
import noppes.npcs.api.item.IItemStack;
import noppes.npcs.api.wrapper.BlockWrapper;
import noppes.npcs.blocks.tiles.TileScripted;
import noppes.npcs.blocks.tiles.TileScripted.TextPlane;
import noppes.npcs.client.TextBlockClient;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.client.renderer.obj.ParameterizedModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlockScriptedRenderer<T extends TileScripted> extends BlockRendererInterface<T, BlockScriptedRenderer.ScriptedRenderState> {

	private static final RandomSource random = RandomSource.create();
    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    private final ItemModelResolver itemModelResolver;
    private final BlockModelResolver blockModelResolver;
    private final Font font;

    public static class ScriptedRenderState extends BlockEntityRenderState {
        public boolean overrideModel;
        public final ItemStackRenderState defaultItem = new ItemStackRenderState();
        public final List<LayerState> layers = new ArrayList<>();
        public final List<TextState> texts = new ArrayList<>();
    }

    public static class LayerState {
        public boolean item;
        public float offsetX, offsetY, offsetZ;
        public float angleX, angleY, angleZ;
        public float scaleX, scaleY, scaleZ;
        public Identifier objModel;
        public final List<String> visibleMeshes = new ArrayList<>();
        public final Map<String, Identifier> materialTextures = new HashMap<>();
        public final ItemStackRenderState itemState = new ItemStackRenderState();
        public final List<BlockLayerState> blockParts = new ArrayList<>();
    }

    public static class BlockLayerState {
        public final BlockModelRenderState model = new BlockModelRenderState();
        public double offsetX, offsetY, offsetZ;
    }

    public static class TextState {
        public final List<Component> lines = new ArrayList<>();
        public int rotationX, rotationY, rotationZ;
        public float offsetX, offsetY, offsetZ;
        public float scale;
    }

	public BlockScriptedRenderer(BlockEntityRendererProvider.Context dispatcher) {
        super(dispatcher);
        itemModelResolver = dispatcher.itemModelResolver();
        blockModelResolver = dispatcher.blockModelResolver();
        font = dispatcher.font();
    }

    @Override
    public ScriptedRenderState createRenderState() { return new ScriptedRenderState(); }

    @Override
    public void extractRenderState(T tile, ScriptedRenderState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(tile, state, breakProgress);
        state.layers.clear();
        state.texts.clear();
        state.overrideModel = overrideModel();
        if (state.overrideModel) {
            itemModelResolver.updateForTopItem(state.defaultItem, new ItemStack(CustomBlocks.scripted),
                    ItemDisplayContext.NONE, tile.getLevel(), null, 0);
            return;
        }
        long now = System.currentTimeMillis();
        for (ILayerBlockModel layer : new ArrayList<>(tile.getLayers())) {
            IItemStack itemModel = layer.getItemModel();
            BlockWrapper blockModel = (BlockWrapper) layer.getBlockModel();
            String objModel = layer.getOBJModel();
            boolean hasItem = !itemModel.isEmpty();
            boolean hasBlock = !blockModel.isEmpty();
            boolean hasObj = objModel != null && !objModel.isEmpty();
            if (!hasItem && !hasBlock && !hasObj) { continue; }
            LayerState layerState = new LayerState();
            layerState.offsetX = layer.getOffset(0);
            layerState.offsetY = layer.getOffset(1);
            layerState.offsetZ = layer.getOffset(2);
            layerState.angleX = axisAngle(layer, 0, now);
            layerState.angleY = axisAngle(layer, 1, now);
            layerState.angleZ = axisAngle(layer, 2, now);
            layerState.scaleX = layer.getScale(0);
            layerState.scaleY = layer.getScale(1);
            layerState.scaleZ = layer.getScale(2);
            if (hasItem) {
                layerState.item = true;
                itemModelResolver.updateForTopItem(layerState.itemState, itemModel.getMCItemStack(),
                        ItemDisplayContext.NONE, tile.getLevel(), null, 0);
            } else if (hasBlock) {
                BlockState blockState = blockModel.getState();
                Level level = tile.getLevel();
                extractBlockParts(tile, level, blockState, layerState);
                if (level != null && random.nextInt(12) == 1) {
                    blockState.getBlock().animateTick(blockState, level, tile.getBlockPos(), random);
                }
            } else {
                layerState.objModel = Identifier.parse(objModel);
                if (layer.getOBJVisibleMeshes() != null) { layerState.visibleMeshes.addAll(layer.getOBJVisibleMeshes()); }
                if (layer.getOBJMaterialsReplase() != null) { layerState.materialTextures.putAll(layer.getOBJMaterialsReplase()); }
            }
            state.layers.add(layerState);
        }
        for (ITextPlane iTextPlane : new ArrayList<>(tile.getTextPlanes())) {
            if (!(iTextPlane instanceof TextPlane textPlane) || iTextPlane.getText().isEmpty()) { continue; }
            if (textPlane.textBlock == null || textPlane.textHasChanged) {
                textPlane.textBlock = new TextBlockClient(textPlane.text, 336, true, Minecraft.getInstance().player);
                textPlane.textHasChanged = false;
            }
            TextState textState = new TextState();
            for (Component line : textPlane.textBlock.lines) { textState.lines.add(line); }
            textState.rotationX = textPlane.rotationX;
            textState.rotationY = textPlane.rotationY;
            textState.rotationZ = textPlane.rotationZ;
            textState.offsetX = textPlane.offsetX;
            textState.offsetY = textPlane.offsetY;
            textState.offsetZ = textPlane.offsetZ;
            textState.scale = textPlane.scale;
            state.texts.add(textState);
        }
    }

    private void extractBlockParts(T tile, Level level, BlockState blockState, LayerState layerState) {
        layerState.blockParts.clear();
        addBlockPart(layerState, blockState, 0.0D, 0.0D, 0.0D);
        if (level == null) { return; }
        BlockPos pos = tile.getBlockPos();
        if (blockState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            DoubleBlockHalf half = blockState.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
            BlockPos otherPos = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(otherPos);
            if (!otherState.is(blockState.getBlock()) || !otherState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                otherState = blockState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                        half == DoubleBlockHalf.LOWER ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
            }
            Vec3 offset = Vec3.atLowerCornerOf(otherPos.subtract(pos));
            addBlockPart(layerState, otherState, offset.x, offset.y, offset.z);
        } else if (blockState.getBlock() instanceof BedBlock && blockState.hasProperty(BedBlock.PART)) {
            BedPart part = blockState.getValue(BedBlock.PART);
            Direction facing = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos otherPos = part == BedPart.FOOT ? pos.relative(facing) : pos.relative(facing.getOpposite());
            BlockState otherState = level.getBlockState(otherPos);
            if (!otherState.is(blockState.getBlock()) || !otherState.hasProperty(BedBlock.PART)) {
                otherState = blockState.setValue(BedBlock.PART, part == BedPart.FOOT ? BedPart.HEAD : BedPart.FOOT);
            }
            Vec3 offset = Vec3.atLowerCornerOf(otherPos.subtract(pos));
            addBlockPart(layerState, otherState, offset.x, offset.y, offset.z);
        }
    }

    private void addBlockPart(LayerState layerState, BlockState state, double offsetX, double offsetY, double offsetZ) {
        BlockLayerState part = new BlockLayerState();
        part.offsetX = offsetX;
        part.offsetY = offsetY;
        part.offsetZ = offsetZ;
        blockModelResolver.update(part.model, state, BLOCK_DISPLAY_CONTEXT);
        layerState.blockParts.add(part);
    }

    private static float axisAngle(ILayerBlockModel layer, int axis, long now) {
        return layer.isRotate(axis) ? ((float) now / layer.getRotateSpeed()) % 360.0F : layer.getRotation(axis);
    }

    @Override
    public void submit(ScriptedRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.overrideModel) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.5F, 0.5F);
            state.defaultItem.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
            return;
        }
        for (LayerState layer : state.layers) {
            poseStack.pushPose();
            poseStack.translate(layer.offsetX, layer.offsetY, layer.offsetZ);
            poseStack.mulPose(Axis.YP.rotationDegrees(layer.angleY));
            poseStack.mulPose(Axis.XP.rotationDegrees(layer.angleX));
            poseStack.mulPose(Axis.ZP.rotationDegrees(layer.angleZ));
            poseStack.scale(layer.scaleX, layer.scaleY, layer.scaleZ);
            if (layer.item) {
                poseStack.translate(0.5F, 0.5F, 0.5F);
                layer.itemState.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            } else if (layer.objModel != null) {
                ParameterizedModel model = ModelBuffer.getParameterizedModel(layer.objModel, layer.visibleMeshes,
                        layer.materialTextures, false, 0);
                ModelBuffer.submit(model, poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY);
            } else {
                for (BlockLayerState part : layer.blockParts) {
                    poseStack.pushPose();
                    poseStack.translate(part.offsetX, part.offsetY, part.offsetZ);
                    part.model.submitMultiLayer(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                    poseStack.popPose();
                }
            }
            poseStack.popPose();
        }
        for (TextState text : state.texts) { submitText(state.lightCoords, text, poseStack, collector); }
    }

    private void submitText(int lightCoords, TextState text, PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(text.rotationY));
        poseStack.mulPose(Axis.XP.rotationDegrees(text.rotationX));
        poseStack.mulPose(Axis.ZP.rotationDegrees(text.rotationZ));
        poseStack.scale(text.scale, text.scale, 1.0F);
        poseStack.translate(text.offsetX, text.offsetY, text.offsetZ);
        float scale = 0.6666667F * 0.0133F;
        poseStack.translate(0.0F, 0.5F, 0.01F);
        poseStack.scale(scale, -scale, scale);
        float lineOffset = text.lines.size() < 14 ? (14.0F - text.lines.size()) / 2.0F : 0.0F;
        for (int i = 0; i < text.lines.size(); i++) {
            var line = text.lines.get(i).getVisualOrderText();
            collector.submitText(poseStack, font.width(line) / -2.0F,
                    (lineOffset + i) * (font.lineHeight - 0.3F), line, false,
                    Font.DisplayMode.NORMAL, lightCoords, 0, 0, 0);
        }
        poseStack.popPose();
    }

    private boolean overrideModel() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ||
                player.getMainHandItem().getItem() == CustomItems.wand ||
                player.getMainHandItem().getItem() == CustomItems.scripter;
    }

}
