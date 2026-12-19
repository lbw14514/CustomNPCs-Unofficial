package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import noppes.npcs.client.model.ModelNpcSlime;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityNpcSlime;

public class LayerSlimeNpc<T extends EntityNpcSlime, M extends EntityModel<? super RenderNPCInterface.NpcRenderState>> extends RenderLayer<RenderNPCInterface.NpcRenderState, M> {

   public final LivingEntityRenderer<T, RenderNPCInterface.NpcRenderState, M> renderer;
   public final EntityModel<HumanoidRenderState> slimeModel = new ModelNpcSlime<>(0);

   public LayerSlimeNpc(LivingEntityRenderer<T, RenderNPCInterface.NpcRenderState, M> renderer) {
      super(renderer);
      this.renderer = renderer;
   }

   @Override
   public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float yRot, float xRot) {
      if (!state.isInvisible) {
         // 26.1 外层粘液模型改走 submitModel 模型状态由 NpcRenderState 驱动
          submitNodeCollector.order(1).submitModel(this.slimeModel, state, poseStack,
                RenderTypes.entityTranslucent(this.renderer.getTextureLocation(state)),
                lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), state.modelTint, null,
                state.outlineColor, null);
      }
   }
}
