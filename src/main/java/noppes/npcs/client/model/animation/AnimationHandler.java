package noppes.npcs.client.model.animation;

import java.util.HashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import noppes.npcs.client.model.ModelNpcPlayer;
import noppes.npcs.client.parts.ModelData;
import noppes.npcs.constants.EnumParts;
import noppes.npcs.entity.EntityNPCInterface;

@SuppressWarnings({"rawtypes", "unchecked"})
public class AnimationHandler {

   private static final HashMap<Integer, AnimationBase> ANIMATIONS = new HashMap<>();

   public static void animateBipedPre(ModelData ignoredData, HumanoidModel<?> bipedModel, LivingEntity livingEntity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
      EntityNPCInterface npc = (EntityNPCInterface) livingEntity;
      bipedModel.body.x = bipedModel.body.y = bipedModel.body.z = 0.0F;
      bipedModel.body.xRot = bipedModel.body.yRot = bipedModel.body.zRot = 0.0F;
      bipedModel.hat.xRot = bipedModel.head.xRot = 0.0F;
      bipedModel.hat.zRot = bipedModel.head.zRot = 0.0F;
      bipedModel.hat.x = bipedModel.head.x = 0.0F;
      bipedModel.hat.y = bipedModel.head.y = 0.0F;
      bipedModel.hat.z = bipedModel.head.z = 0.0F;
      bipedModel.leftLeg.xRot = 0.0F;
      bipedModel.leftLeg.yRot = 0.0F;
      bipedModel.leftLeg.zRot = 0.0F;
      bipedModel.rightLeg.xRot = 0.0F;
      bipedModel.rightLeg.yRot = 0.0F;
      bipedModel.rightLeg.zRot = 0.0F;
      bipedModel.leftArm.x = 0.0F;
      bipedModel.leftArm.y = 2.0F;
      bipedModel.leftArm.z = 0.0F;
      bipedModel.rightArm.x = 0.0F;
      bipedModel.rightArm.y = 2.0F;
      bipedModel.rightArm.z = 0.0F;
      AnimationBase animation = getAnimationFor(npc.currentAnimation);
      if (animation != null) {
         // 动画接口尚未迁移到 HumanoidRenderState，这里按旧擦除签名调用 有坑
         animation.animatePre(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, livingEntity, (HumanoidModel) bipedModel, npc.animationStart);
      }
   }

   public static void animateBipedPost(ModelData data, HumanoidModel<?> bipedModel, LivingEntity livingEntity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
      EntityNPCInterface npc = (EntityNPCInterface) livingEntity;
      if (livingEntity.isSleeping() && bipedModel.head.xRot < 0.0F) {
         bipedModel.head.xRot = 90.0F;
         bipedModel.hat.xRot = 90.0F;
      }
      AnimationBase animation = getAnimationFor(npc.currentAnimation);
      if (animation != null) {
         animation.animatePost(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, livingEntity, (HumanoidModel) bipedModel, npc.animationStart);
      }

      // 26.1 蹲姿来自 HumanoidRenderState，模型上已没有 crouching 字段
      if (livingEntity.isCrouching()) {
         bipedModel.body.xRot = 0.5F / data.getPartConfig(EnumParts.BODY).scaleY;
      }

      if (bipedModel instanceof PlayerModel playerModel) {
         copyPose(playerModel.leftPants, playerModel.leftLeg);
         copyPose(playerModel.rightPants, playerModel.rightLeg);
         copyPose(playerModel.leftSleeve, playerModel.leftArm);
         copyPose(playerModel.rightSleeve, playerModel.rightArm);
         copyPose(playerModel.jacket, playerModel.body);
      } else if (bipedModel instanceof ModelNpcPlayer npcPlayer) {
         copyPose(npcPlayer.leftPants, npcPlayer.leftLeg);
         copyPose(npcPlayer.rightPants, npcPlayer.rightLeg);
         copyPose(npcPlayer.leftSleeve, npcPlayer.leftArm);
         copyPose(npcPlayer.rightSleeve, npcPlayer.rightArm);
         copyPose(npcPlayer.jacket, npcPlayer.body);
      }

      copyPose(bipedModel.hat, bipedModel.head);
   }

   // 26.1 ModelPart 移除了 copyFrom，用 storePose/loadPose 等价复制变换
   private static void copyPose(ModelPart target, ModelPart source) {
      target.loadPose(source.storePose());
      target.visible = source.visible;
   }

   public static void addAnimation(int enumAnimation, AnimationBase animationBase) { ANIMATIONS.put(enumAnimation, animationBase); }

   @SuppressWarnings("unused")
   public static HashMap<Integer, AnimationBase> getAllAnimations() { return ANIMATIONS; }

   public static AnimationBase getAnimationFor(int animation) { return ANIMATIONS.get(animation); }

   static {
      addAnimation(0, new AniBlank());
      addAnimation(1, new AniSit());
      addAnimation(2, new AniBlank());
      addAnimation(3, new AniHug());
      addAnimation(5, new AniDancing());
      addAnimation(6, new AniAim());
      addAnimation(7, new AniCrawling());
      addAnimation(8, new AniPoint());
      addAnimation(10, new AniWaving());
      addAnimation(11, new AniBow());
      addAnimation(12, new AniNo());
      addAnimation(13, new AniYes());
      addAnimation(14, new AniBlank());
      addAnimation(4, new AnimationBase() {
         public void animatePre(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel model, int animationStart) {
            // 26.1 蹲姿由 HumanoidRenderState.isCrouching 驱动，旧 model.crouching 开关已移除 有坑
         }

         public void animatePost(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel model, int animationStart) {
            // 同上 26.1 模型不再保存蹲姿标志 有坑
         }
      });
      addAnimation(9, new AnimationBase() {
         public void animatePre(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel model, int animationStart) {
         }

         public void animatePost(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel model, int animationStart) {
            model.hat.xRot = model.head.xRot = 0.7F;
         }
      });
   }

}
