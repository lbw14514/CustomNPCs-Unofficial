package noppes.npcs.client.renderer.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Vector3f;

public abstract class BlockRendererInterface<T extends BlockEntity, S extends BlockEntityRenderState> implements BlockEntityRenderer<T, S> {
	//protected static final Identifier Steel = Identifier.fromNamespaceAndPath("customnpcs", "textures/models/Steel.png");
	
    public static float colorTable[][] = {
        {
            1.0F, 1.0F, 1.0F
        }, {
            0.95F, 0.7F, 0.2F
        }, {
            0.9F, 0.5F, 0.85F
        }, {
            0.6F, 0.7F, 0.95F
        }, {
            0.9F, 0.9F, 0.2F
        }, {
            0.5F, 0.8F, 0.1F
        }, {
            0.95F, 0.7F, 0.8F
        }, {
            0.3F, 0.3F, 0.3F
        }, {
            0.6F, 0.6F, 0.6F
        }, {
            0.3F, 0.6F, 0.7F
        }, {
            0.7F, 0.4F, 0.9F
        }, {
            0.2F, 0.4F, 0.8F
        }, {
            0.5F, 0.4F, 0.3F
        }, {
            0.4F, 0.5F, 0.2F
        }, {
            0.8F, 0.3F, 0.3F
        }, {
            0.1F, 0.1F, 0.1F
        }
    };

    public BlockRendererInterface(BlockEntityRendererProvider.Context dispatcher) {

    }

    public boolean playerTooFar(BlockEntity tile){
		Minecraft mc = Minecraft.getInstance();
        double d6 = mc.getCameraEntity().getX() - tile.getBlockPos().getX();
        double d7 = mc.getCameraEntity().getY() - tile.getBlockPos().getY();
        double d8 = mc.getCameraEntity().getZ() - tile.getBlockPos().getZ();

        return d6 * d6 + d7 * d7 + d8 * d8 > specialRenderDistance() * specialRenderDistance();
	}
	
	public int specialRenderDistance(){
		return 20;
	}

    protected static void submitLineBox(SubmitNodeCollector collector, PoseStack poseStack,
                                        float minX, float minY, float minZ,
                                        float maxX, float maxY, float maxZ,
                                        int color, float width) {
        collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
            edge(pose, buffer, minX, minY, minZ, maxX, minY, minZ, color, width);
            edge(pose, buffer, maxX, minY, minZ, maxX, minY, maxZ, color, width);
            edge(pose, buffer, maxX, minY, maxZ, minX, minY, maxZ, color, width);
            edge(pose, buffer, minX, minY, maxZ, minX, minY, minZ, color, width);
            edge(pose, buffer, minX, maxY, minZ, maxX, maxY, minZ, color, width);
            edge(pose, buffer, maxX, maxY, minZ, maxX, maxY, maxZ, color, width);
            edge(pose, buffer, maxX, maxY, maxZ, minX, maxY, maxZ, color, width);
            edge(pose, buffer, minX, maxY, maxZ, minX, maxY, minZ, color, width);
            edge(pose, buffer, minX, minY, minZ, minX, maxY, minZ, color, width);
            edge(pose, buffer, maxX, minY, minZ, maxX, maxY, minZ, color, width);
            edge(pose, buffer, maxX, minY, maxZ, maxX, maxY, maxZ, color, width);
            edge(pose, buffer, minX, minY, maxZ, minX, maxY, maxZ, color, width);
        });
    }

    private static void edge(PoseStack.Pose pose, VertexConsumer buffer,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             int color, float width) {
        Vector3f normal = new Vector3f(x2 - x1, y2 - y1, z2 - z1);
        if (normal.lengthSquared() > 1.0E-12F) { normal.normalize(); } else { normal.set(0.0F, 1.0F, 0.0F); }
        buffer.addVertex(pose, x1, y1, z1).setColor(color).setNormal(pose, normal).setLineWidth(width);
        buffer.addVertex(pose, x2, y2, z2).setColor(color).setNormal(pose, normal).setLineWidth(width);
    }
}
