package noppes.npcs.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

public class ModelNPCGolem extends EntityModel<HumanoidRenderState> {
   // 26.1 骑乘姿态由 HumanoidRenderState.isPassenger 驱动 这里保留标记供旧调用方读
   public boolean riding;

   public ModelPart head;
   public ModelPart hat;
   public ModelPart body;
   public ModelPart rightArm;
   public ModelPart leftArm;
   public ModelPart rightLeg;
   public ModelPart leftLeg;
   private ModelPart bipedLowerBody;

   public ModelNPCGolem() {
      this(0.0F);
   }

   public ModelNPCGolem(float f) {
      super(createLayer(f).bakeRoot());
      this.head = this.root().getChild("head");
      this.hat = this.root().getChild("hat");
      this.body = this.root().getChild("body");
      this.bipedLowerBody = this.root().getChild("lower_body");
      this.rightArm = this.root().getChild("right_arm");
      this.leftArm = this.root().getChild("left_arm");
      this.leftLeg = this.root().getChild("left_leg");
      this.rightLeg = this.root().getChild("right_leg");
   }

   // 26.1 模型改用原版 ModelPart 几何保持旧数值不变
   private static LayerDefinition createLayer(float f) {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();

      root.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-4.0F, -12.0F, -5.5F, 8.0F, 10.0F, 8.0F, new CubeDeformation(f))
            .texOffs(24, 0).addBox(-1.0F, -5.0F, -7.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(f)),
            PartPose.offset(0.0F, -7.0F, -2.0F));
      root.addOrReplaceChild("hat", CubeListBuilder.create()
            .texOffs(0, 85).addBox(-4.0F, -12.0F, -5.5F, 8.0F, 10.0F, 8.0F, new CubeDeformation(f + 0.5F)),
            PartPose.offset(0.0F, -7.0F, -2.0F));
      root.addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(0, 40).addBox(-9.0F, -2.0F, -6.0F, 18.0F, 12.0F, 11.0F, new CubeDeformation(f + 0.2F))
            .texOffs(0, 21).addBox(-9.0F, -2.0F, -6.0F, 18.0F, 8.0F, 11.0F, new CubeDeformation(f)),
            PartPose.offset(0.0F, -7.0F, 0.0F));
      root.addOrReplaceChild("lower_body", CubeListBuilder.create()
            .texOffs(0, 70).addBox(-4.5F, 10.0F, -3.0F, 9.0F, 5.0F, 6.0F, new CubeDeformation(f + 0.5F))
            .texOffs(30, 70).addBox(-4.5F, 6.0F, -3.0F, 9.0F, 9.0F, 6.0F, new CubeDeformation(f + 0.4F)),
            PartPose.offset(0.0F, -7.0F, 0.0F));
      root.addOrReplaceChild("right_arm", CubeListBuilder.create()
            .texOffs(60, 21).addBox(-13.0F, -2.5F, -3.0F, 4.0F, 30.0F, 6.0F, new CubeDeformation(f + 0.2F))
            .texOffs(80, 21).addBox(-13.0F, -2.5F, -3.0F, 4.0F, 20.0F, 6.0F, new CubeDeformation(f))
            .texOffs(100, 21).addBox(-13.0F, -2.5F, -3.0F, 4.0F, 20.0F, 6.0F, new CubeDeformation(f + 1.0F)),
            PartPose.offset(0.0F, -7.0F, 0.0F));
      root.addOrReplaceChild("left_arm", CubeListBuilder.create()
            .texOffs(60, 58).addBox(9.0F, -2.5F, -3.0F, 4.0F, 30.0F, 6.0F, new CubeDeformation(f + 0.2F))
            .texOffs(80, 58).addBox(9.0F, -2.5F, -3.0F, 4.0F, 20.0F, 6.0F, new CubeDeformation(f))
            .texOffs(100, 58).addBox(9.0F, -2.5F, -3.0F, 4.0F, 20.0F, 6.0F, new CubeDeformation(f + 1.0F)),
            PartPose.offset(0.0F, -7.0F, 0.0F));
      root.addOrReplaceChild("left_leg", CubeListBuilder.create()
            .texOffs(37, 0).addBox(-3.5F, -3.0F, -3.0F, 6.0F, 16.0F, 5.0F, new CubeDeformation(f)),
            PartPose.offset(-4.0F, 11.0F, 0.0F));
      root.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror()
            .texOffs(60, 0).addBox(-3.5F, -3.0F, -3.0F, 6.0F, 16.0F, 5.0F, new CubeDeformation(f)),
            PartPose.offset(5.0F, 11.0F, 0.0F));
      return LayerDefinition.create(mesh, 128, 128);
   }

   @Override
   public void setupAnim(HumanoidRenderState state) {
      super.setupAnim(state);
      this.riding = state.isPassenger;
      this.head.yRot = state.yRot / 57.295776F;
      this.head.xRot = state.xRot / 57.295776F;
      this.hat.yRot = this.head.yRot;
      this.hat.xRot = this.head.xRot;
      this.leftLeg.xRot = -1.5F * this.triangleWave(state.walkAnimationPos) * state.walkAnimationSpeed;
      this.rightLeg.xRot = 1.5F * this.triangleWave(state.walkAnimationPos) * state.walkAnimationSpeed;
      this.leftLeg.yRot = 0.0F;
      this.rightLeg.yRot = 0.0F;
      float attackTime = state.attackTime;
      float f6 = Mth.sin(attackTime * 3.1415927F);
      float f7 = Mth.sin((16.0F - (1.0F - attackTime) * (1.0F - attackTime)) * 3.1415927F);
      if ((double)attackTime > 0.0D) {
         this.rightArm.zRot = 0.0F;
         this.leftArm.zRot = 0.0F;
         this.rightArm.yRot = -(0.1F - f6 * 0.6F);
         this.leftArm.yRot = 0.1F - f6 * 0.6F;
         this.rightArm.xRot = -1.5707964F;
         this.leftArm.xRot = -1.5707964F;
         this.rightArm.xRot -= f6 * 1.2F - f7 * 0.4F;
         this.leftArm.xRot -= f6 * 1.2F - f7 * 0.4F;
      } else {
         this.rightArm.xRot = (-0.2F + 1.5F * this.triangleWave(state.walkAnimationPos)) * state.walkAnimationSpeed;
         this.leftArm.xRot = (-0.2F - 1.5F * this.triangleWave(state.walkAnimationPos)) * state.walkAnimationSpeed;
         this.body.yRot = 0.0F;
         this.rightArm.yRot = 0.0F;
         this.leftArm.yRot = 0.0F;
         this.rightArm.zRot = 0.0F;
         this.leftArm.zRot = 0.0F;
      }

      if (this.riding) {
         this.rightArm.xRot -= 0.62831855F;
         this.leftArm.xRot -= 0.62831855F;
         this.leftLeg.xRot = -1.2566371F;
         this.rightLeg.xRot = -1.2566371F;
         this.leftLeg.yRot = 0.31415927F;
         this.rightLeg.yRot = -0.31415927F;
      }
   }

   private float triangleWave(float par1) {
      return (Math.abs(par1 % (float) 13.0 - (float) 13.0 * 0.5F) - (float) 13.0 * 0.25F) / ((float) 13.0 * 0.25F);
   }

}
