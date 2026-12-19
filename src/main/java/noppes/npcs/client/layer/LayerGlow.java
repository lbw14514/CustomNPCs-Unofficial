package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityCustomNpc;

@OnlyIn(Dist.CLIENT)
public class LayerGlow<T extends EntityCustomNpc, M extends HumanoidModel<? super RenderNPCInterface.NpcRenderState>> extends RenderLayer<RenderNPCInterface.NpcRenderState, M> {

   public LayerGlow(RenderLayerParent<RenderNPCInterface.NpcRenderState, M> npcRenderer) {
      super(npcRenderer);
   }

   // 26.1 发光覆盖层由提交节点整模型重绘 不再直接写 VertexConsumer
   @Override
   public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float yRot, float xRot) {
      if (!(state.npc instanceof EntityCustomNpc npc)) { return; }
      if (npc.display.getOverlayTexture().isEmpty()) { return; }
      if (npc.textureGlowLocation == null) {
         npc.textureGlowLocation = Identifier.parse(npc.display.getOverlayTexture());
      }
      RenderType type = npc.display.isOverlayGlowing()
            ? RenderTypes.entityTranslucentEmissive(npc.textureGlowLocation)
            : RenderTypes.entityTranslucent(npc.textureGlowLocation);
      submitNodeCollector.order(1).submitModel(getParentModel(), state, poseStack, type, lightCoords,
            LivingEntityRenderer.getOverlayCoords(state, 0.0F), state.modelTint, null, state.outlineColor, null);
   }
}
