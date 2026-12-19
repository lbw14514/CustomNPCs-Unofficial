package noppes.npcs.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.entity.EntityNpcSlime;

@OnlyIn(Dist.CLIENT)
public class ModelNpcSlime<T extends EntityNpcSlime> extends EntityModel<HumanoidRenderState> {

   private final ModelPart outerBody;
   private final ModelPart innerBody;
   private final ModelPart slimeRightEye;
   private final ModelPart slimeLeftEye;
   private final ModelPart slimeMouth;
   private final boolean small;

   public ModelNpcSlime(int par1) {
      super(createLayer(par1).bakeRoot());
      this.small = par1 <= 0;
      this.outerBody = this.root().getChild("outer");
      if (par1 > 0) {
         this.innerBody = this.root().getChild("inner");
         this.slimeRightEye = this.root().getChild("right_eye");
         this.slimeLeftEye = this.root().getChild("left_eye");
         this.slimeMouth = this.root().getChild("mouth");
      } else {
         this.innerBody = null;
         this.slimeRightEye = null;
         this.slimeLeftEye = null;
         this.slimeMouth = null;
      }
   }

   private static LayerDefinition createLayer(int par1) {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      // 26.1 模型部件改为原版 ModelPart 由 submitModel 驱动 几何数据保持旧坐标不变
      root.addOrReplaceChild("outer", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, 32.0F, -8.0F, 16.0F, 16.0F, 16.0F), PartPose.ZERO);
      if (par1 > 0) {
         root.addOrReplaceChild("inner", CubeListBuilder.create().texOffs(0, 32).addBox(-3.0F, 17.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.ZERO);
         root.addOrReplaceChild("right_eye", CubeListBuilder.create().texOffs(0, 0).addBox(-3.25F, 18.0F, -3.5F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
         root.addOrReplaceChild("left_eye", CubeListBuilder.create().texOffs(0, 4).addBox(1.25F, 18.0F, -3.5F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
         root.addOrReplaceChild("mouth", CubeListBuilder.create().texOffs(0, 8).addBox(0.0F, 21.0F, -3.5F, 1.0F, 1.0F, 1.0F), PartPose.ZERO);
      }
      return LayerDefinition.create(mesh, 64, 64);
   }

   @Override
   public void setupAnim(HumanoidRenderState state) {
      super.setupAnim(state);
      // 小尺寸只画外层并整体缩到一半 大尺寸画内层和五官
      this.outerBody.visible = this.small;
      if (this.small) {
         this.outerBody.xScale = 0.5F;
         this.outerBody.yScale = 0.5F;
         this.outerBody.zScale = 0.5F;
      }
      if (this.innerBody != null) {
         this.innerBody.visible = !this.small;
         this.slimeRightEye.visible = !this.small;
         this.slimeLeftEye.visible = !this.small;
         this.slimeMouth.visible = !this.small;
      }
   }
}
