package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.wrapper.ItemStackWrapper;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityNPCInterface;

public class LayerBackItem<T extends EntityNPCInterface, M extends HumanoidModel<? super RenderNPCInterface.NpcRenderState>> extends LayerInterface<T, M> {

   public LayerBackItem(RenderLayerParent<RenderNPCInterface.NpcRenderState, M> render) {
      super(render);
   }

   @Override
   public void submitLayer(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
      ItemStack itemstack = ItemStackWrapper.MCItem(this.npc.inventory.getRightHand());
      if (NoppesUtilServer.isItemStackNull(itemstack) || this.npc.isAttacking()) { return; }
      Item item = itemstack.getItem();
      if (item instanceof BlockItem) { return; }
      poseStack.pushPose();
      this.base.body.translateAndRotate(poseStack);
      poseStack.translate(0.0F, 0.36F, 0.14F);
      poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
      if (itemstack.is(ItemTags.SWORDS)) {
         poseStack.mulPose(Axis.XN.rotationDegrees(180.0F));
      }
      // 26.1 物品模型改为状态提交 拿不到旧 BakedModel 的 thirdPersonRightHand 变换 统一用原版常见缩放 0.85 近似 有坑
      poseStack.scale(0.85F, 0.85F, 0.85F);
      ItemStackRenderState itemState = new ItemStackRenderState();
      Minecraft.getInstance().getItemModelResolver().updateForLiving(itemState, itemstack, ItemDisplayContext.NONE, this.npc);
      itemState.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
      poseStack.popPose();
   }

   @Override
   public void rotate(PoseStack matrixStack, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
   }

}
