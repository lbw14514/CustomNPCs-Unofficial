package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import noppes.npcs.client.model.ModelNpcDragon;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityNpcDragon;

/**
 * 龙模型靠多次叠画脖子和翅膀表达弯曲 无法放进单次 ModelPart 渲染
 * 这里用自定义几何提交在缓冲阶段调用模型旧的立即绘制。
 */
public class LayerDragonModel<M extends ModelNpcDragon<?>> extends RenderLayer<RenderNPCInterface.NpcRenderState, M> {
   private final Function<RenderNPCInterface.NpcRenderState, Identifier> texture;

   public LayerDragonModel(RenderLayerParent<RenderNPCInterface.NpcRenderState, M> renderer, Function<RenderNPCInterface.NpcRenderState, Identifier> texture) {
      super(renderer);
      this.texture = texture;
   }

   @Override
   public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float yRot, float xRot) {
      if (!(state.npc instanceof EntityNpcDragon)) { return; }
      submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(this.texture.apply(state)), (pose, vertexConsumer) -> {
         PoseStack local = new PoseStack();
         local.last().set(pose);
         M model = this.getParentModel();
         // 渲染器共享同一模型实例 回放前按捕获的状态重算部件姿态 避免被后提交的实体覆盖
         model.setupAnim(state);
         int tint = state.modelTint;
         float red = tint == -1 ? 1.0F : (tint >> 16 & 255) / 255.0F;
         float green = tint == -1 ? 1.0F : (tint >> 8 & 255) / 255.0F;
         float blue = tint == -1 ? 1.0F : (tint & 255) / 255.0F;
         int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
         model.renderToBuffer(local, vertexConsumer, lightCoords, overlay, red, green, blue, 1.0F);
      });
   }
}
