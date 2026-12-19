package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import noppes.npcs.client.parts.*;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.constants.BodyPart;
import noppes.npcs.constants.EnumParts;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.shared.common.util.NopVector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LayerParts<T extends EntityCustomNpc, M extends HumanoidModel<? super RenderNPCInterface.NpcRenderState>> extends RenderLayer<RenderNPCInterface.NpcRenderState, M> {

   public LayerParts(RenderLayerParent<RenderNPCInterface.NpcRenderState, M> render) { super(render); }

   @Override
   public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float yRot, float xRot) {
      if (!(state.npc instanceof EntityCustomNpc player)) { return; }
      ModelData data = ModelData.get(player);
      HumanoidModel<?> model = getParentModel();
      for (MpmPartData part : data.mpmParts) {
         MpmPart mp = part.getPart();
         if (mp != null && mp.renderType != PartRenderType.NONE && mp.isEnabled) {
            rotate(data, (MpmPartAbstractClient) mp, player, model, state.walkAnimationPos, state.walkAnimationSpeed, state.partialTick, state.ageInTicks, yRot, xRot);
            submitPart(part, (MpmPartAbstractClient) mp, poseStack, submitNodeCollector, lightCoords, player, model, data);
         }
      }
      data.startMoveAnimation = false;
      data.startAnimation = false;
   }

   private static void submitPart(MpmPartData data, MpmPartAbstractClient partC, PoseStack mStack, SubmitNodeCollector collector, int lightMapUV,
                                  EntityCustomNpc player, HumanoidModel<?> model, ModelData pdata) {
      drawPart(data, partC, mStack, lightMapUV, player, model, pdata, (part, stack) -> {
         // 26.1 部件仍按旧顶点接口自绘 这里先用记录缓冲抓下顶点再按原 RenderType 提交自定义几何
         RecordedBuffers.buffers.clear();
         partC.render(data, stack, RecordedBuffers.INSTANCE, lightMapUV, player);
         RecordedBuffers.submit(collector);
      });
   }

   /**
    * 26.1 旧立即缓冲在提交阶段不可用 用记录顶点再回放的方式把部件自绘几何转成提交节点。
    * 顶点已带当时 mStack 的变换 回放时用单位姿态 不再二次变换。
    */
   private static final class RecordedBuffers implements MultiBufferSource {
      static final RecordedBuffers INSTANCE = new RecordedBuffers();
      static final Map<RenderType, List<RecordedVertex>> buffers = new LinkedHashMap<>();

      @Override
      public VertexConsumer getBuffer(RenderType renderType) {
         return new Recorder(buffers.computeIfAbsent(renderType, key -> new ArrayList<>()));
      }

      static void submit(SubmitNodeCollector collector) {
         for (Map.Entry<RenderType, List<RecordedVertex>> entry : buffers.entrySet()) {
            RenderType type = entry.getKey();
            List<RecordedVertex> vertices = entry.getValue();
            PoseStack identity = new PoseStack();
            collector.submitCustomGeometry(identity, type, (pose, buffer) -> {
               for (RecordedVertex vertex : vertices) { vertex.writeTo(buffer); }
            });
         }
         buffers.clear();
      }
   }

   private static final class Recorder implements VertexConsumer {
      private final List<RecordedVertex> vertices;
      private RecordedVertex current;

      private Recorder(List<RecordedVertex> vertices) { this.vertices = vertices; }

      @Override
      public VertexConsumer addVertex(float x, float y, float z) {
         current = new RecordedVertex();
         current.x = x;
         current.y = y;
         current.z = z;
         vertices.add(current);
         return this;
      }

      @Override
      public VertexConsumer setColor(int r, int g, int b, int a) {
         if (current != null) { current.color = (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | b & 255; }
         return this;
      }

      @Override
      public VertexConsumer setColor(int color) {
         if (current != null) { current.color = color; }
         return this;
      }

      @Override
      public VertexConsumer setUv(float u, float v) {
         if (current != null) { current.u = u; current.v = v; }
         return this;
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         if (current != null) { current.uv1u = u; current.uv1v = v; }
         return this;
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         if (current != null) { current.uv2u = u; current.uv2v = v; }
         return this;
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         if (current != null) { current.nx = x; current.ny = y; current.nz = z; }
         return this;
      }

      @Override
      public VertexConsumer setLineWidth(float width) {
         if (current != null) { current.lineWidth = width; }
         return this;
      }
   }

   private static final class RecordedVertex {
      float x;
      float y;
      float z;
      int color = -1;
      float u;
      float v;
      int uv1u;
      int uv1v;
      int uv2u;
      int uv2v;
      float nx;
      float ny = 1.0F;
      float nz;
      float lineWidth = 1.0F;

      void writeTo(VertexConsumer buffer) {
         buffer.addVertex(x, y, z);
         buffer.setColor(color);
         buffer.setUv(u, v);
         buffer.setUv1(uv1u, uv1v);
         buffer.setUv2(uv2u, uv2v);
         buffer.setNormal(nx, ny, nz);
         buffer.setLineWidth(lineWidth);
      }
   }

   private interface PartDrawer {
      void draw(MpmPartAbstractClient part, PoseStack stack);
   }

   public static void renderPart(MpmPartData data, MpmPartAbstractClient partC, PoseStack mStack, MultiBufferSource typeBuffer, int lightMapUV,
                                 EntityCustomNpc player, HumanoidModel<?> model, ModelData pdata) {
      drawPart(data, partC, mStack, lightMapUV, player, model, pdata, (part, stack) -> part.render(data, stack, typeBuffer, lightMapUV, player));
   }

   private static void drawPart(MpmPartData data, MpmPartAbstractClient partC, PoseStack mStack, int lightMapUV, EntityCustomNpc player,
                                HumanoidModel<?> model, ModelData pdata, PartDrawer drawer) {
      mStack.pushPose();
      boolean shouldRender = true;
      if (partC.bodyPart == BodyPart.HEAD) { model.head.translateAndRotate(mStack); }
      if (partC.bodyPart == BodyPart.BODY) { model.body.translateAndRotate(mStack); }
      ModelPartWrapper rModelPart;
      ModelPartWrapper lModelPart;
      ModelPartConfig config;
      if (partC.bodyPart == BodyPart.LEGS) {
         rModelPart = partC.getPart("right_leg");
         lModelPart = partC.getPart("left_leg");
         if (rModelPart != null) {
            shouldRender = false;
            mStack.pushPose();
            config = pdata.getPartConfig(EnumParts.LEG_RIGHT);
            mStack.translate(0.0F, config.transY * 2.0F, 0.0F);
            mStack.scale(config.scaleX, config.scaleY, config.scaleZ);
            if (lModelPart != null) { lModelPart.setVisible(false); }
            rModelPart.setVisible(true);
            drawer.draw(partC, mStack);
            mStack.popPose();
         }
         if (lModelPart != null) {
            shouldRender = false;
            mStack.pushPose();
            config = pdata.getPartConfig(EnumParts.LEG_LEFT);
            mStack.translate(0.0F, config.transY * 2.0F, 0.0F);
            mStack.scale(config.scaleX, config.scaleY, config.scaleZ);
            if (rModelPart != null) { rModelPart.setVisible(false); }
            lModelPart.setVisible(true);
            drawer.draw(partC, mStack);
            mStack.popPose();
         }
         if (shouldRender) {
            config = pdata.getPartConfig(EnumParts.LEG_LEFT);
            mStack.translate(0.0F, config.transY * 2.0F, 0.0F);
            mStack.scale(config.scaleX, config.scaleY, config.scaleZ);
         }
      }
      if (partC.bodyPart == BodyPart.ARMS) {
         rModelPart = partC.getPart("right_arm");
         lModelPart = partC.getPart("left_arm");
         if (rModelPart != null) {
            shouldRender = false;
            mStack.pushPose();
            config = pdata.getPartConfig(EnumParts.ARM_RIGHT);
            mStack.translate(0.25F * (config.scaleX - 1.0F), config.transY + (1.0F - config.scaleY) * 0.125F, 0.0F);
            mStack.scale(config.scaleX, config.scaleY, config.scaleZ);
            if (lModelPart != null) { lModelPart.setVisible(false); }
            rModelPart.setVisible(true);
            drawer.draw(partC, mStack);
            mStack.popPose();
         }
         if (lModelPart != null) {
            shouldRender = false;
            mStack.pushPose();
            config = pdata.getPartConfig(EnumParts.ARM_LEFT);
            mStack.translate(-0.25F * (config.scaleX - 1.0F), config.transY + (1.0F - config.scaleY) * 0.125F, 0.0F);
            mStack.scale(config.scaleX, config.scaleY, config.scaleZ);
            if (rModelPart != null) { rModelPart.setVisible(false); }
            lModelPart.setVisible(true);
            drawer.draw(partC, mStack);
            mStack.popPose();
         }
         if (shouldRender) {
            config = pdata.getPartConfig(EnumParts.ARM_LEFT);
            mStack.translate(0.0F, config.transY + (1.0F - config.scaleY) * 0.125F, 0.0F);
            mStack.scale(config.scaleX, config.scaleY, config.scaleZ);
         }
      }
      if (shouldRender) { drawer.draw(partC, mStack); }
      mStack.popPose();
   }

   private static void rotate(ModelData playerdata, MpmPartAbstractClient part, EntityCustomNpc player, HumanoidModel<?> base, float limbSwing, float limbSwingAmount, float partialTicks, float age, float ignoredNetHeadYaw, float ignoredHeadPitch) {
      part.animationData.animation(19, (int)age, partialTicks);
      if ((double)limbSwingAmount > 0.01D) {
         if (player.onGround()) {
            if (player.ais.getAnimation() == 7) { playerdata.setAnimation(7); }
            else { playerdata.setAnimation(15); }
         }
         else { playerdata.setAnimation(17); }
      }
      else if (player.ais.getAnimation() == 0) { playerdata.setAnimation(16); }
      else { playerdata.setAnimation(player.ais.getAnimation()); }
      int moveAnimation = playerdata.getMoveAnimation(player);
      if (playerdata.startMoveAnimation) { part.animationData.start(moveAnimation); }
      boolean didAnimation = false;
      if (playerdata.animation != 0) {
         if (playerdata.startAnimation) { part.animationData.start(playerdata.animation); }
         didAnimation = part.animationData.animation(playerdata.animation, (int)age, partialTicks);
      }
      if (didAnimation || moveAnimation != 16 && moveAnimation != 18) {
         part.animationData.animation(moveAnimation, Mth.cos(limbSwing * 0.6662F) * limbSwingAmount / 2.0F + 0.5F);
      }
      else {
         part.animationData.animation(moveAnimation, (int)age, partialTicks);
      }
      ModelPartWrapper modelPartL;
      if (part.animationType == PartBehaviorType.LEGS) {
         modelPartL = part.getPart("right_leg");
         if (modelPartL != null) {
            modelPartL.setRot(new NopVector3f(base.rightLeg.xRot, base.rightLeg.yRot, base.rightLeg.zRot));
            modelPartL.setPos(new NopVector3f(base.rightLeg.x, base.rightLeg.y, base.rightLeg.z));
         }
         modelPartL = part.getPart("left_leg");
         if (modelPartL != null) {
            modelPartL.setRot(new NopVector3f(base.leftLeg.xRot, base.leftLeg.yRot, base.leftLeg.zRot));
            modelPartL.setPos(new NopVector3f(base.leftLeg.x, base.leftLeg.y, base.leftLeg.z));
         }
      }
      if (part.animationType == PartBehaviorType.ARMS) {
         modelPartL = part.getPart("right_arm");
         if (modelPartL != null) {
            modelPartL.setRot(new NopVector3f(base.rightArm.xRot, base.rightArm.yRot, base.rightArm.zRot));
            modelPartL.setPos(new NopVector3f(base.rightArm.x, base.rightArm.y, base.rightArm.z));
         }
         modelPartL = part.getPart("left_arm");
         if (modelPartL != null) {
            modelPartL.setRot(new NopVector3f(base.leftArm.xRot, base.leftArm.yRot, base.leftArm.zRot));
            modelPartL.setPos(new NopVector3f(base.leftArm.x, base.leftArm.y, base.leftArm.z));
         }
      }
      if (part.animationType == PartBehaviorType.BEARD) {
         part.rot = part.rot.set(base.head.xRot < 0.0F ? 0.0F : -base.head.xRot, part.rot.y, part.rot.z);
      }
      if (part.animationType == PartBehaviorType.HAIR) {
         ModelPart head = base.head;
         if (head.xRot < 0.0F) {
            part.rot = part.rot.set(-head.xRot * 1.2F, part.rot.y, part.rot.z);
            if (head.xRot > -1.0F) { part.pos = part.pos.set(part.pos.x, -head.xRot * 1.5F, -head.xRot * 1.5F); }
         }
         else { part.pos = NopVector3f.ZERO; }
      }
      float rot;
      float motion;
      float speed;
      float y;
      ModelPartWrapper modelPart;
      if (part.animationType == PartBehaviorType.WINGS) {
         modelPart = part.getPart("right_wing");
         modelPartL = part.getPart("left_wing");
         if (player.level().isEmptyBlock(player.blockPosition().below())) {
            speed = Math.abs(Mth.sin(limbSwing * 0.033F + 3.1415927F) * 0.4F) * limbSwingAmount;
            y = 0.55F + 0.5F * speed;
            rot = motion = y * 0.5F * Mth.sin(age * 0.35F);
         } else {
            motion = Mth.cos(age * 0.09F) * 0.05F + 0.05F;
            rot = Mth.sin(age * 0.067F) * 0.05F;
         }
         modelPart.setRot(modelPart.oriRot.add(rot, rot, motion));
         modelPartL.setRot(modelPartL.oriRot.add(rot, -rot, -motion));
      }
      if (part.animationType == PartBehaviorType.WINGS2) {
         modelPart = part.getPart("right_wing");
         modelPartL = part.getPart("left_wing");
         if (player.level().isEmptyBlock(player.blockPosition().below())) {
            motion = Math.abs(Mth.sin(limbSwing * 0.033F + 3.1415927F) * 0.4F) * limbSwingAmount;
            speed = 0.55F + 0.5F * motion;
            y = Mth.sin(age * 0.35F);
            rot = y * 0.5F * speed;
         }
         else { rot = Mth.sin(age * 0.07F) * 0.44F; }
         modelPart.setRot(modelPart.oriRot.add(0.0F, rot, 0.0F));
         modelPartL.setRot(modelPartL.oriRot.add(0.0F, -rot, 0.0F));
      }
   }

}
