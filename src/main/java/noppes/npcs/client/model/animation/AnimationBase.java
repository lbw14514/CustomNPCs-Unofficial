package noppes.npcs.client.model.animation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public interface AnimationBase {

   void animatePre(float var1, float var2, float var3, float var4, float var5, Entity var6, HumanoidModel<?> var7, int var8);

   void animatePost(float var1, float var2, float var3, float var4, float var5, Entity var6, HumanoidModel<?> var7, int var8);


   // 26.1 attackTime 属于 HumanoidRenderState 旧动画接口只能拿模型 这里从实体补回旧值
   static float attackTime(Entity entity) {
      if (entity instanceof LivingEntity living) {
         float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
         return Mth.lerp(partial, living.oAttackAnim, living.attackAnim);
      }
      return 0.0F;
   }

}
