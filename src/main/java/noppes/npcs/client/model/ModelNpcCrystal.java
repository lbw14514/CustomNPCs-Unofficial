package noppes.npcs.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import noppes.npcs.entity.EntityNpcCrystal;
import org.joml.Quaternionf;

public class ModelNpcCrystal<T extends EntityNpcCrystal> extends EntityModel<HumanoidRenderState> {

   private static final float SIN_45 = (float)Math.sin(0.7853981633974483D);
   private final ModelPart rootScale;
   private final ModelPart rootShift;
   private final ModelPart spin;
   private final ModelPart lift;
   private final ModelPart scaleA;
   private final ModelPart rotA;
   private final ModelPart scaleB;
   private final ModelPart rotB;

   public ModelNpcCrystal() {
      super(createLayer().bakeRoot());
      this.rootScale = this.root().getChild("root_scale");
      this.rootShift = this.rootScale.getChild("root_shift");
      this.spin = this.rootShift.getChild("spin");
      this.lift = this.spin.getChild("lift");
      this.scaleA = this.lift.getChild("scale_a");
      this.rotA = this.scaleA.getChild("rot_a");
      this.scaleB = this.rotA.getChild("scale_b");
      this.rotB = this.scaleB.getChild("rot_b");
   }

   // 26.1 末影水晶的三段旋转合并成嵌套空部件 用 rotateBy 写入任意四元数旋转
   private static LayerDefinition createLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition rootScale = root.addOrReplaceChild("root_scale", CubeListBuilder.create(), PartPose.ZERO);
      PartDefinition rootShift = rootScale.addOrReplaceChild("root_shift", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, 0.0F));
      rootShift.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 16).addBox(-6.0F, 16.0F, -6.0F, 12.0F, 4.0F, 12.0F), PartPose.ZERO);
      PartDefinition spin = rootShift.addOrReplaceChild("spin", CubeListBuilder.create(), PartPose.ZERO);
      PartDefinition lift = spin.addOrReplaceChild("lift", CubeListBuilder.create(), PartPose.ZERO);
      lift.addOrReplaceChild("crystal_a", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
      PartDefinition scaleA = lift.addOrReplaceChild("scale_a", CubeListBuilder.create(), PartPose.ZERO);
      PartDefinition rotA = scaleA.addOrReplaceChild("rot_a", CubeListBuilder.create(), PartPose.ZERO);
      rotA.addOrReplaceChild("crystal_b", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
      PartDefinition scaleB = rotA.addOrReplaceChild("scale_b", CubeListBuilder.create(), PartPose.ZERO);
      PartDefinition rotB = scaleB.addOrReplaceChild("rot_b", CubeListBuilder.create(), PartPose.ZERO);
      rotB.addOrReplaceChild("crystal_c", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
      return LayerDefinition.create(mesh, 64, 32);
   }

   @Override
   public void setupAnim(HumanoidRenderState state) {
      super.setupAnim(state);
      float f = state.ageInTicks;
      float f1 = Mth.sin(f * 0.2F) / 2.0F + 0.5F;
      f1 += f1 * f1;
      float par3 = f * 3.0F;
      float par4 = f1 * 0.2F;
      Quaternionf q = new Quaternionf().setAngleAxis(1.0471976F, SIN_45, 0.0F, SIN_45);
      Quaternionf yRot = new Quaternionf().rotateY(par3);

      this.rootScale.xScale = 2.0F;
      this.rootScale.yScale = 2.0F;
      this.rootScale.zScale = 2.0F;
      this.spin.yRot = par3;
      this.lift.y = (0.1F + par4) * 16.0F;
      this.lift.rotateBy(q);

      float sca = 0.875F;
      this.scaleA.xScale = sca;
      this.scaleA.yScale = sca;
      this.scaleA.zScale = sca;
      this.rotA.rotateBy(q);
      this.rotA.rotateBy(yRot);

      this.scaleB.xScale = sca;
      this.scaleB.yScale = sca;
      this.scaleB.zScale = sca;
      this.rotB.rotateBy(q);
      this.rotB.rotateBy(yRot);
   }
}
