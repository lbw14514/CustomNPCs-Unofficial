package noppes.npcs.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.blocks.custom.CustomBlockPortal;
import noppes.npcs.client.renderer.items.BlockCustomPortalItemRenderer;
import noppes.npcs.items.ItemNpcBlock;
import noppes.npcs.shared.common.util.LogWriter;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.function.Consumer;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public class CustomTileEntityItemStackRenderer implements SpecialModelRenderer<ItemStack> {

   public static final Identifier ID = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "npc_block_item");
   private static CustomTileEntityItemStackRenderer i = null;
   private final HashMap<Block, BlockEntity> data = new HashMap<>();
   private final BlockCustomPortalItemRenderer portalRenderer = new BlockCustomPortalItemRenderer();

   public static CustomTileEntityItemStackRenderer instance() {
       if (i == null) {
           i = new CustomTileEntityItemStackRenderer();
       }
       return i;
   }

   @SubscribeEvent
   public static void register(RegisterSpecialModelRendererEvent event) {
       event.register(ID, Unbaked.MAP_CODEC);
   }

   @Override
   public @Nullable ItemStack extractArgument(ItemStack stack) {
       return stack.getItem() instanceof ItemNpcBlock ? stack : null;
   }

   @Override
   public void submit(@Nullable ItemStack stack, PoseStack poseStack, SubmitNodeCollector collector,
                      int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
       if (stack == null || !(stack.getItem() instanceof ItemNpcBlock item)) { return; }
       if (item.block instanceof CustomBlockPortal) {
           portalRenderer.submit(stack, poseStack, collector, lightCoords, overlayCoords, hasFoil, outlineColor);
           return;
       }
       submitBlockEntity(item, poseStack, collector, lightCoords);
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private void submitBlockEntity(ItemNpcBlock item, PoseStack poseStack, SubmitNodeCollector collector, int lightCoords) {
       if (!(item.block instanceof BaseEntityBlock block)) { return; }
       BlockEntity tile = data.get(item.block);
       if (tile == null) {
           tile = block.newBlockEntity(BlockPos.ZERO, item.block.defaultBlockState());
           if (tile == null) { return; }
           data.put(item.block, tile);
       }
       BlockEntityRenderer renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(tile);
       if (renderer == null) { return; }
       try {
           // 物品预览没有世界坐标 直接让已注册的方块实体渲染器生成物品姿态的渲染状态
           BlockEntityRenderState state = (BlockEntityRenderState) renderer.createRenderState();
           renderer.extractRenderState(tile, state, 0.0F, Vec3.ZERO, null);
           state.lightCoords = lightCoords;
           renderer.submit(state, poseStack, collector, new CameraRenderState());
       } catch (Exception e) {
           LogWriter.error("Error render block item \"" + item.block + "\"", e);
       }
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

   public record Unbaked() implements SpecialModelRenderer.Unbaked<ItemStack> {
       public static final Unbaked INSTANCE = new Unbaked();
       public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(INSTANCE);

       @Override
       public SpecialModelRenderer<ItemStack> bake(SpecialModelRenderer.BakingContext context) {
           return CustomTileEntityItemStackRenderer.instance();
       }

       @Override
       public MapCodec<Unbaked> type() { return MAP_CODEC; }
   }
}
