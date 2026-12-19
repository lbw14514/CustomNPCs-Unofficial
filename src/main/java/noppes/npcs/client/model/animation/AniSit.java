package noppes.npcs.client.model.animation;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class AniSit implements AnimationBase {

    public void animatePre(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel<?> model, int animationStart) {
        // 26.1 骑乘姿态由 HumanoidRenderState.isPassenger 驱动 模型不再持有 riding 字段 有坑
    }

    public void animatePost(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel<?> model, int animationStart) {
        // 模型拿不到渲染状态 这里补做原版 isPassenger 的坐姿 已是乘客时原版 setupAnim 已摆过 跳过
        if (entity.isPassenger()) { return; }
        model.rightArm.xRot += (float)(-Math.PI / 5);
        model.leftArm.xRot += (float)(-Math.PI / 5);
        model.rightLeg.xRot = -1.4137167F;
        model.rightLeg.yRot = (float)(Math.PI / 10);
        model.rightLeg.zRot = 0.07853982F;
        model.leftLeg.xRot = -1.4137167F;
        model.leftLeg.yRot = (float)(-Math.PI / 10);
        model.leftLeg.zRot = -0.07853982F;
    }

}
