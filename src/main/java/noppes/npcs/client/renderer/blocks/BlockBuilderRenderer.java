package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.blocks.tiles.TileBuilder;
import noppes.npcs.schematics.Schematic;
import noppes.npcs.schematics.SchematicWrapper;

public class BlockBuilderRenderer<T extends TileBuilder> extends BlockRendererInterface<T, BlockBuilderRenderer.BuilderRenderState> {

    public static Schematic schematic = null;
    public static BlockPos pos = null;

    public static class BuilderRenderState extends BlockEntityRenderState {
        public boolean visible;
        public int width;
        public int height;
        public int length;
    }

    public BlockBuilderRenderer(Context dispatcher) { super(dispatcher); }

    @Override
    public BuilderRenderState createRenderState() { return new BuilderRenderState(); }

    @Override
    public void extractRenderState(T tile, BuilderRenderState state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(tile, state, breakProgress);
        LocalPlayer player = Minecraft.getInstance().player;
        state.visible = player != null && player.isCreative();
        SchematicWrapper schem = tile.getSchematic();
        if (schem == null) {
            state.width = 2;
            state.height = 2;
            state.length = 2;
        } else if (tile.rotation % 2 == 0) {
            state.width = schem.schema.getWidth();
            state.height = schem.schema.getHeight();
            state.length = schem.schema.getLength();
        } else {
            state.width = schem.schema.getLength();
            state.height = schem.schema.getHeight();
            state.length = schem.schema.getWidth();
        }
    }

    @Override
    public void submit(BuilderRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) { return; }
        poseStack.pushPose();
        poseStack.translate(1.0F, 0.0F, 1.0F);
        submitLineBox(collector, poseStack, 0.0F, 0.0F, 0.0F,
                state.width, state.height, state.length, 0xFFFF0000, 1.0F);
        poseStack.popPose();
    }

}
