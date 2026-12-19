package noppes.npcs.mixin.client.model.geom;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import noppes.npcs.client.ClientProxy;
import noppes.npcs.client.parts.ModelPartConfig;
import noppes.npcs.constants.EnumParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModelPart.class, priority = 498)
public class ModelPartMixin {

   @Unique
   public ModelPartConfig cnpcs$config;

   @Inject(
           at = {@At("HEAD")},
           method = {"translateAndRotate"}
   )
   private void translateAndRotatePre(PoseStack mStack, CallbackInfo callbackInfo) {
      cnpcs$config = cnpcs$getConfig();
      if (cnpcs$config != null) {
         mStack.translate(cnpcs$config.transX, cnpcs$config.transY, cnpcs$config.transZ);
      }
   }

   @Inject(
           at = {@At("TAIL")},
           method = {"translateAndRotate"}
   )
   private void translateAndRotatePost(PoseStack mStack, CallbackInfo callbackInfo) {
      cnpcs$config = cnpcs$getConfig();
      if (cnpcs$config != null) {
         mStack.scale(cnpcs$config.scaleX, cnpcs$config.scaleY, cnpcs$config.scaleZ);
      }
   }

   @Unique
   private ModelPartConfig cnpcs$getConfig() {
      if (ClientProxy.data == null) {
         return null;
      }
      // 26.1 盔甲层改渲染状态 不再暴露旧 inner/outer 模型 这里只匹配玩家基础模型
      PlayerModel playerModel = ClientProxy.playerModel;
      if (playerModel == null) {
         return null;
      }
      ModelPart model = (ModelPart) (Object) this;
      if (model == playerModel.body || model == playerModel.jacket) {
         return ClientProxy.data.getPartConfig(EnumParts.BODY);
      }
      if (model == playerModel.head || model == playerModel.hat) {
         return ClientProxy.data.getPartConfig(EnumParts.HEAD);
      }
      if (model == playerModel.leftLeg || model == playerModel.leftPants) {
         return ClientProxy.data.getPartConfig(EnumParts.LEG_LEFT);
      }
      if (model == playerModel.rightLeg || model == playerModel.rightPants) {
         return ClientProxy.data.getPartConfig(EnumParts.LEG_RIGHT);
      }
      if (model == playerModel.leftArm || model == playerModel.leftSleeve) {
         return ClientProxy.data.getPartConfig(EnumParts.ARM_LEFT);
      }
      if (model == playerModel.rightArm || model == playerModel.rightSleeve) {
         return ClientProxy.data.getPartConfig(EnumParts.ARM_RIGHT);
      }
      return null;
   }

}
