package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.model.ModelHeadwear;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.client.model.Model2DRenderer;

public class LayerHeadwear<T extends EntityNPCInterface, M extends HumanoidModel<? super RenderNPCInterface.NpcRenderState>>
        extends LayerInterface<T, M>
        implements LayerPreRender {

   private final ModelHeadwear headwear = new ModelHeadwear();

   public LayerHeadwear(RenderLayerParent<RenderNPCInterface.NpcRenderState, M> render) {
      super(render);
   }

   @Override
   public void submitLayer(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
      if (CustomNpcs.HeadWearType != 1 || this.npc.textureLocation == null) { return; }
      preRender(this.npc);
      float red = 1.0F;
      float green = 1.0F;
      float blue = 1.0F;
      if (this.npc.hurtTime <= 0 && this.npc.deathTime <= 0) {
         int color = this.npc.display.getTint();
         red = (float)(color >> 16 & 255) / 255.0F;
         green = (float)(color >> 8 & 255) / 255.0F;
         blue = (float)(color & 255) / 255.0F;
      }
      final float r = red;
      final float g = green;
      final float b = blue;
      final float a = this.alpha();
      final Identifier texture = this.npc.textureLocation;
      final HumanoidModel<?> model = this.base;
      final int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(npc.hurtTime > 0 || npc.deathTime > 0));
      // 26.1 头部饰品仍是自绘线条模型 用自定义几何提交 延迟到缓冲阶段再写入顶点
      submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, vertexConsumer) -> {
         PoseStack local = new PoseStack();
         local.last().set(pose);
         model.head.translateAndRotate(local);
         Model2DRenderer.textureOverride = texture;
         this.headwear.render(local, vertexConsumer, lightCoords, overlay, r, g, b, a);
         Model2DRenderer.textureOverride = null;
      });
   }

   @Override
   public void rotate(PoseStack matrixStack, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   @Override
   public void preRender(EntityCustomNpc npc) {
      this.base.hat.visible = this.base.head.visible && CustomNpcs.HeadWearType != 1;
      if (!this.base.hat.visible) {
         this.headwear.config = null;
      }
   }
}
