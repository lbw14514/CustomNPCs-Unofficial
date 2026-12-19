package noppes.npcs.client.renderer.items;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.blocks.custom.CustomBlockPortal;
import noppes.npcs.client.renderer.blocks.BlockPortalRenderer;
import noppes.npcs.items.ItemNpcBlock;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public class BlockCustomPortalItemRenderer implements SpecialModelRenderer<ItemStack> {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "portal_item");
    private static final float[][] STATES = {
            {0.0f, 0.0f, 0.25f, 1.0f, 1.0f, 0.65f},
            {0.35f, 0.0f, 0.0f, 0.65f, 1.0f, 1.0f},
            {0.0f, 0.35f, 0.0f, 1.0f, 0.65f, 1.0f},
    };
    private static final long STATE_MS = 2000L;
    private static final long CYCLE_MS = 3L * STATE_MS;

    public BlockCustomPortalItemRenderer() {
    }

    @SubscribeEvent
    public static void register(RegisterSpecialModelRendererEvent event) {
        event.register(ID, Unbaked.MAP_CODEC);
    }

    @Override
    public @Nullable ItemStack extractArgument(ItemStack stack) {
        return stack.getItem() instanceof ItemNpcBlock itemBlock && itemBlock.getBlock() instanceof CustomBlockPortal ? stack : null;
    }

    @Override
    public void submit(@Nullable ItemStack stack, PoseStack poseStack, SubmitNodeCollector collector,
                       int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
        if (stack == null || !(stack.getItem() instanceof ItemNpcBlock itemBlock) ||
                !(itemBlock.getBlock() instanceof CustomBlockPortal portal)) {
            return;
        }
        Identifier sky = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/environment/" + portal.getCustomName() + "_sky.png");
        Identifier texture = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/entity/" + portal.getCustomName() + "_portal.png");
        RenderType renderType = BlockPortalRenderer.getRenderType(portal.getCustomName(), sky, texture);

        long time = System.currentTimeMillis() % CYCLE_MS;
        int stateIndex = (int) (time / STATE_MS);
        float progress = (time % STATE_MS) / (float) STATE_MS;
        float[] current = STATES[stateIndex];
        float[] next = STATES[(stateIndex + 1) % STATES.length];
        float minX = lerp(current[0], next[0], progress);
        float minY = lerp(current[1], next[1], progress);
        float minZ = lerp(current[2], next[2], progress);
        float maxX = lerp(current[3], next[3], progress);
        float maxY = lerp(current[4], next[4], progress);
        float maxZ = lerp(current[5], next[5], progress);

        collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();
            renderFace(matrix, consumer, Direction.SOUTH, minX, minY, minZ, maxX, maxY, maxZ, lightCoords, overlayCoords);
            renderFace(matrix, consumer, Direction.NORTH, minX, minY, minZ, maxX, maxY, maxZ, lightCoords, overlayCoords);
            renderFace(matrix, consumer, Direction.EAST, minX, minY, minZ, maxX, maxY, maxZ, lightCoords, overlayCoords);
            renderFace(matrix, consumer, Direction.WEST, minX, minY, minZ, maxX, maxY, maxZ, lightCoords, overlayCoords);
            renderFace(matrix, consumer, Direction.UP, minX, minY, minZ, maxX, maxY, maxZ, lightCoords, overlayCoords);
            renderFace(matrix, consumer, Direction.DOWN, minX, minY, minZ, maxX, maxY, maxZ, lightCoords, overlayCoords);
        });
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        for (float x : new float[]{0.0F, 1.0F}) {
            for (float y : new float[]{0.0F, 1.0F}) {
                for (float z : new float[]{0.0F, 1.0F}) {
                    output.accept(new Vector3f(x, y, z));
                }
            }
        }
    }

    private float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private void renderFace(Matrix4f matrix, VertexConsumer consumer, Direction face,
                            float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                            int light, int overlay) {
        float r = 1.0F, g = 1.0F, b = 1.0F, a = 1.0F;
        switch (face) {
            case SOUTH -> {
                BlockPortalRenderer.vertex(consumer, matrix, minX, minY, maxZ, r, g, b, a, 0, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, minY, maxZ, r, g, b, a, 1, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, maxY, maxZ, r, g, b, a, 1, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, minX, maxY, maxZ, r, g, b, a, 0, 1, light, overlay);
            }
            case NORTH -> {
                BlockPortalRenderer.vertex(consumer, matrix, minX, maxY, minZ, r, g, b, a, 0, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, maxY, minZ, r, g, b, a, 1, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, minY, minZ, r, g, b, a, 1, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, minX, minY, minZ, r, g, b, a, 0, 0, light, overlay);
            }
            case EAST -> {
                BlockPortalRenderer.vertex(consumer, matrix, maxX, maxY, minZ, r, g, b, a, 0, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, maxY, maxZ, r, g, b, a, 1, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, minY, maxZ, r, g, b, a, 1, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, minY, minZ, r, g, b, a, 0, 1, light, overlay);
            }
            case WEST -> {
                BlockPortalRenderer.vertex(consumer, matrix, minX, minY, minZ, r, g, b, a, 0, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, minX, minY, maxZ, r, g, b, a, 1, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, minX, maxY, maxZ, r, g, b, a, 1, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, minX, maxY, minZ, r, g, b, a, 0, 0, light, overlay);
            }
            case UP -> {
                BlockPortalRenderer.vertex(consumer, matrix, minX, maxY, maxZ, r, g, b, a, 0, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, maxY, maxZ, r, g, b, a, 1, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, maxY, minZ, r, g, b, a, 1, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, minX, maxY, minZ, r, g, b, a, 0, 0, light, overlay);
            }
            case DOWN -> {
                BlockPortalRenderer.vertex(consumer, matrix, minX, minY, minZ, r, g, b, a, 0, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, minY, minZ, r, g, b, a, 1, 0, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, maxX, minY, maxZ, r, g, b, a, 1, 1, light, overlay);
                BlockPortalRenderer.vertex(consumer, matrix, minX, minY, maxZ, r, g, b, a, 0, 1, light, overlay);
            }
        }
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<ItemStack> {
        public static final Unbaked INSTANCE = new Unbaked();
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(INSTANCE);

        @Override
        public SpecialModelRenderer<ItemStack> bake(SpecialModelRenderer.BakingContext context) {
            return new BlockCustomPortalItemRenderer();
        }

        @Override
        public MapCodec<Unbaked> type() { return MAP_CODEC; }
    }

}
