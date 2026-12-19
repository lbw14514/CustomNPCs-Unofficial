package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import noppes.npcs.client.parts.ModelData;
import noppes.npcs.client.parts.ModelPartData;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.client.model.NopModelPart;

import java.awt.*;

public abstract class LayerInterface<T extends EntityNPCInterface, M extends HumanoidModel<? super RenderNPCInterface.NpcRenderState>> extends RenderLayer<RenderNPCInterface.NpcRenderState, M> {

   protected RenderLayerParent<RenderNPCInterface.NpcRenderState, M> render;
   protected EntityCustomNpc npc;
   protected ModelData playerdata;
   public HumanoidModel<?> base;
   private int color;

   public LayerInterface(RenderLayerParent<RenderNPCInterface.NpcRenderState, M> renderIn) {
      super(renderIn);
      render = renderIn;
      base = renderIn.getModel();
   }

   public void setColor(ModelPartData data, LivingEntity entity) { }

   protected float red() { return npc.hurtTime <= 0 && npc.deathTime <= 0 ? (float)(color >> 16 & 255) / 255.0F : 1.0F; }

   protected float green() { return npc.hurtTime <= 0 && npc.deathTime <= 0 ? (float)(color >> 8 & 255) / 255.0F : 0.0F; }

   protected float blue() { return npc.hurtTime <= 0 && npc.deathTime <= 0 ? (float)(color & 255) / 255.0F : 0.0F; }

   protected float alpha() {
      boolean flag = !npc.isInvisible();
      boolean flag1 = !flag && Minecraft.getInstance().player != null && !npc.isInvisibleTo(Minecraft.getInstance().player);
      return flag1 ? 0.15F : 0.99F;
   }

   public void preRender(ModelPartData data) {
      if (npc.hurtTime <= 0 && npc.deathTime <= 0) {
         color = data.color;
         int white = new Color(0xFFFFFF).getRGB();
         if (npc.display.getTint() != white) {
            if (data.color != white) { color = blend(data.color, npc.display.getTint(), 0.5F); }
            else { color = npc.display.getTint(); }
         }
      }
   }

   public int blend(int color1, int color2, float ratio) {
      if (ratio >= 1.0F) {
         return color2;
      } else if (ratio <= 0.0F) {
         return color1;
      } else {
         int aR = (color1 & 16711680) >> 16;
         int aG = (color1 & '\uff00') >> 8;
         int aB = color1 & 255;
         int bR = (color2 & 16711680) >> 16;
         int bG = (color2 & '\uff00') >> 8;
         int bB = color2 & 255;
         int R = (int)((float)aR + (float)(bR - aR) * ratio);
         int G = (int)((float)aG + (float)(bG - aG) * ratio);
         int B = (int)((float)aB + (float)(bB - aB) * ratio);
         return R << 16 | G << 8 | B;
      }
   }

   @Override
   public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float yRot, float xRot) {
      // 26.1 渲染改为状态提交 子类需要的实时部件数据仍从 state.npc 读取
      if (!(state.npc instanceof EntityCustomNpc custom)) { return; }
      if (Minecraft.getInstance().player != null && custom.isInvisibleTo(Minecraft.getInstance().player)) { return; }
      npc = custom;
      playerdata = custom.modelData;
      base = render.getModel();
      float limbSwing = state.walkAnimationPos;
      float limbSwingAmount = state.walkAnimationSpeed;
      float partialTicks = state.partialTick;
      float ageInTicks = state.ageInTicks;
      rotate(poseStack, limbSwing, limbSwingAmount, partialTicks, ageInTicks, yRot, xRot);
      poseStack.pushPose();
      submitLayer(poseStack, submitNodeCollector, lightCoords, state, limbSwing, limbSwingAmount, partialTicks, ageInTicks, yRot, xRot);
      poseStack.popPose();
   }

   public RenderType getRenderType(ModelPartData data) {
      Identifier resource = npc.textureLocation;
      if (!data.playerTexture) {
         resource = data.getResource();
      }

      return RenderTypes.entityTranslucent(resource);
   }

   public void setRotation(NopModelPart model, float x, float y, float z) {
      model.xRot = x;
      model.yRot = y;
      model.zRot = z;
   }

   public abstract void submitLayer(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch);

   public abstract void rotate(PoseStack var1, float var2, float var3, float var4, float var5, float var6, float var7);

}
