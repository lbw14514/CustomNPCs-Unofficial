package noppes.npcs.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityNpcClassicPlayer;
import org.jetbrains.annotations.NotNull;

public class ModelClassicPlayer<T extends EntityNpcClassicPlayer> extends ModelNpcPlayer {

   public ModelClassicPlayer(ModelPart model, float ignoredScale) {
      super(model, false);
   }

   @Override
   public void setupAnim(@NotNull RenderNPCInterface.NpcRenderState state) {
      super.setupAnim(state);
      float limbSwing = state.walkAnimationPos;
      float limbSwingAmount = state.walkAnimationSpeed;
      // 旧逻辑疾跑时手臂摆动系数为 1 否则 2 26.1 状态里没有疾跑标记 这里按非疾跑处理 有坑
      float j = 2.0F;
      if (state.npc != null && state.npc.isSprinting()) {
         j = 1.0F;
      }
      rightArm.xRot += Mth.cos(limbSwing * 0.6662F + 3.1415927F) * j * limbSwingAmount;
      leftArm.xRot += Mth.cos(limbSwing * 0.6662F) * j * limbSwingAmount;
      leftArm.zRot += (Mth.cos(limbSwing * 0.2812F) - 1.0F) * limbSwingAmount;
      rightArm.zRot += (Mth.cos(limbSwing * 0.2312F) + 1.0F) * limbSwingAmount;
      this.leftSleeve.xRot = this.leftArm.xRot;
      this.leftSleeve.yRot = this.leftArm.yRot;
      this.leftSleeve.zRot = this.leftArm.zRot;
      this.rightSleeve.xRot = this.rightArm.xRot;
      this.rightSleeve.yRot = this.rightArm.yRot;
      this.rightSleeve.zRot = this.rightArm.zRot;
   }

}
