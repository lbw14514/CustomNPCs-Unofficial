package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.blocks.custom.CustomChest;
import noppes.npcs.blocks.custom.tiles.CustomTileEntityChest;

// ChestRenderer
public class BlockChestRenderer<T extends CustomTileEntityChest> extends BlockRendererInterface<T, BlockChestRenderer.ChestState> {

    private final ModelPart lid;
    private final ModelPart bottom;
    private final ModelPart lock;
    private final ChestModel chestModel;
    private final SpriteGetter sprites;

    public static class ChestState extends BlockEntityRenderState {
        public boolean valid;
        public float open;
        public Direction facing = Direction.SOUTH;
        public Identifier chestTexture;
    }

    public BlockChestRenderer(BlockEntityRendererProvider.Context dispatcher) {
        super(dispatcher);
        ModelPart root = dispatcher.bakeLayer(ModelLayers.CHEST);
        bottom = root.getChild("bottom");
        lid = root.getChild("lid");
        lock = root.getChild("lock");
        chestModel = new ChestModel(root);
        sprites = dispatcher.sprites();
    }

    @Override
    public ChestState createRenderState() { return new ChestState(); }

    @Override
    public void extractRenderState(T te, ChestState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(te, state, breakProgress);
        Level level = te.getLevel();
        BlockState blockstate = level != null ? te.getBlockState()
                : te.block.defaultBlockState().setValue(CustomChest.FACING, Direction.SOUTH);
        state.valid = blockstate.getBlock() instanceof CustomChest chest && chest.isChest;
        if (!state.valid) { return; }
        state.facing = blockstate.getValue(CustomChest.FACING);
        state.chestTexture = te.chestTexture;
        float openness = te.getOpenNess(partialTicks);
        openness = 1.0F - openness;
        state.open = 1.0F - openness * openness * openness;
    }

    @Override
    public void submit(ChestState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.valid) { return; }
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing.toYRot()));
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        if (state.chestTexture == null) {
            chestModel.setupAnim(state.open);
            collector.submitModel(chestModel, state.open, poseStack, state.lightCoords, OverlayTexture.NO_OVERLAY, -1,
                    Sheets.chooseSprite(ChestRenderState.ChestMaterialType.REGULAR, ChestType.SINGLE),
                    sprites, 0, state.breakProgress);
        } else {
            // 自定义箱子贴图是独立资源 不走原版 chest 图集 直接按实体裁切管线提交
            lid.xRot = -(state.open * ((float) Math.PI / 2F));
            lock.xRot = lid.xRot;
            RenderType renderType = RenderTypes.entityCutout(state.chestTexture);
            collector.submitModelPart(lid, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            collector.submitModelPart(lock, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            collector.submitModelPart(bottom, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        }
        poseStack.popPose();
    }

}
