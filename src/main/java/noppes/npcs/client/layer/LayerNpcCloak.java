package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import noppes.npcs.client.model.ModelNpcPlayer;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityNPCInterface;
import org.joml.Quaternionf;

public class LayerNpcCloak<T extends EntityNPCInterface, M extends HumanoidModel<? super RenderNPCInterface.NpcRenderState>> extends LayerInterface<T, M> {

   // 26.1 PlayerModel 不再自带斗篷模型 单独烘焙原版斗篷部件复用贴图
   private final NpcCapeModel capeModel = new NpcCapeModel();

   public LayerNpcCloak(RenderLayerParent<RenderNPCInterface.NpcRenderState, M> render) {
      super(render);
   }

   @Override
   public void submitLayer(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
      if (npc.textureCloakLocation == null) {
         if (npc.display.getCapeTexture() == null || npc.display.getCapeTexture().isEmpty() || !(base instanceof ModelNpcPlayer)) { return; }
         npc.textureCloakLocation = Identifier.tryParse(npc.display.getCapeTexture());
      }
      if (npc.textureCloakLocation == null) { return; }
      ItemStack chestStack = npc.getItemBySlot(EquipmentSlot.CHEST);
      if (chestStack.is(Items.ELYTRA)) { return; }
      poseStack.pushPose();
      poseStack.translate(0.0F, 0.0F, 0.125F);
      submitNodeCollector.submitModel(this.capeModel, state, poseStack, RenderTypes.entityTranslucent(npc.textureCloakLocation),
            lightCoords, OverlayTexture.NO_OVERLAY, state.modelTint, null, state.outlineColor, null);
      poseStack.popPose();
   }

   @Override
   public void rotate(PoseStack matrixStack, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   private static final class NpcCapeModel extends EntityModel<RenderNPCInterface.NpcRenderState> {
      private final ModelPart cape;

      private NpcCapeModel() {
         super(PlayerCapeModel.createCapeLayer().bakeRoot());
         this.cape = this.root().getChild("body").getChild("cape");
      }

      @Override
      public void setupAnim(RenderNPCInterface.NpcRenderState state) {
         super.setupAnim(state);
         if (!(state.npc instanceof EntityNPCInterface npc)) { return; }
         float partialTicks = state.partialTick;
         double d0 = Mth.lerp(partialTicks, npc.prevChasingPosX, npc.chasingPosX) - Mth.lerp(partialTicks, npc.xo, npc.getX());
         double d1 = Mth.lerp(partialTicks, npc.prevChasingPosY, npc.chasingPosY) - Mth.lerp(partialTicks, npc.yo, npc.getY());
         double d2 = Mth.lerp(partialTicks, npc.prevChasingPosZ, npc.chasingPosZ) - Mth.lerp(partialTicks, npc.zo, npc.getZ());
         float f = npc.yBodyRot;
         double d3 = Mth.sin(f * 0.017453292F);
         double d4 = -Mth.cos(f * 0.017453292F);
         float f1 = (float)d1 * 10.0F;
         f1 = Mth.clamp(f1, -6.0F, 32.0F);
         float f2 = (float)(d0 * d3 + d2 * d4) * 100.0F;
         f2 = Mth.clamp(f2, 0.0F, 150.0F);
         float f3 = (float)(d0 * d4 - d2 * d3) * 100.0F;
         f3 = Mth.clamp(f3, -20.0F, 20.0F);
         if (f2 < 0.0F) { f2 = 0.0F; }
         // 26.1 实体没有 walkDistO/walkDist 直接取行走动画插值位置
         f1 += Mth.sin(npc.walkAnimation.position(partialTicks) * 6.0F) * 32.0F * partialTicks;
         if (npc.isCrouching()) { f1 += 25.0F; }
         // 原版斗篷部件初始带 Y 轴 180 度 先把这次旋转抵消再套用 NPC 追尾姿态
         Quaternionf rotation = new Quaternionf().rotateY((float)-Math.PI)
               .rotateX((6.0F + f2 / 2.0F + f1) * (float)(Math.PI / 180.0))
               .rotateZ(f3 / 2.0F * (float)(Math.PI / 180.0))
               .rotateY((180.0F - f3 / 2.0F) * (float)(Math.PI / 180.0));
         this.cape.rotateBy(rotation);
      }
   }
}
