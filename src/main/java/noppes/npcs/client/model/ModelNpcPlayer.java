package noppes.npcs.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.HumanoidArm;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.parts.ModelData;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.constants.BodyPart;
import noppes.npcs.entity.EntityCustomNpc;

/**
 * 26.1 PlayerModel 固定消费 AvatarRenderState 而 NPC 渲染状态是 NpcRenderState
 * 这里沿用玩家皮肤各层部件但直接消费 NpcRenderState 不用改 RenderCustomNpc 的泛型边界
 */
public class ModelNpcPlayer extends HumanoidModel<RenderNPCInterface.NpcRenderState> {
   public final ModelPart leftSleeve;
   public final ModelPart rightSleeve;
   public final ModelPart leftPants;
   public final ModelPart rightPants;
   public final ModelPart jacket;
   private final boolean slim;

   public ModelNpcPlayer(ModelPart root, boolean slim) {
      super(root, RenderTypes::entityTranslucent);
      this.slim = slim;
      this.leftSleeve = this.leftArm.getChild("left_sleeve");
      this.rightSleeve = this.rightArm.getChild("right_sleeve");
      this.leftPants = this.leftLeg.getChild("left_pants");
      this.rightPants = this.rightLeg.getChild("right_pants");
      this.jacket = this.body.getChild("jacket");
   }

   @Override
   public void setupAnim(RenderNPCInterface.NpcRenderState state) {
      super.setupAnim(state);
      // 26.1 PlayerModel 从 AvatarRenderState 读显示开关 NPC 这里改读隐藏部位配置
      boolean body = true;
      boolean head = true;
      boolean leftArm = true;
      boolean rightArm = true;
      boolean leftLeg = true;
      boolean rightLeg = true;
      if (state.npc instanceof EntityCustomNpc npc) {
         ModelData data = ModelData.get(npc);
         leftLeg = !data.hiddenParts.contains(BodyPart.LEFT_LEG);
         rightLeg = !data.hiddenParts.contains(BodyPart.RIGHT_LEG);
         leftArm = !data.hiddenParts.contains(BodyPart.LEFT_ARM);
         rightArm = !data.hiddenParts.contains(BodyPart.RIGHT_ARM);
         body = !data.hiddenParts.contains(BodyPart.BODY);
         head = !data.hiddenParts.contains(BodyPart.HEAD);
      }
      this.leftLeg.visible = leftLeg;
      this.rightLeg.visible = rightLeg;
      this.leftArm.visible = leftArm;
      this.rightArm.visible = rightArm;
      this.body.visible = body;
      this.head.visible = head;
      // 旧 LayerHeadwear.preRender 每次都按 HeadWearType 决定原版帽子层是否显示 这里补回
      this.hat.visible = head && CustomNpcs.HeadWearType != 1;
      this.jacket.visible = body;
      this.leftSleeve.visible = leftArm;
      this.rightSleeve.visible = rightArm;
      this.leftPants.visible = leftLeg;
      this.rightPants.visible = rightLeg;
   }

   @Override
   public void translateToHand(RenderNPCInterface.NpcRenderState state, HumanoidArm arm, PoseStack poseStack) {
      this.root().translateAndRotate(poseStack);
      ModelPart part = this.getArm(arm);
      if (this.slim) {
         float offset = 0.5F * (arm == HumanoidArm.RIGHT ? 1 : -1);
         part.x += offset;
         part.translateAndRotate(poseStack);
         part.x -= offset;
      } else {
         part.translateAndRotate(poseStack);
      }
   }
}
