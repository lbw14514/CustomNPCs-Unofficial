package noppes.npcs.shared.client.model.util;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import noppes.npcs.CustomNpcs;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public class CustomRenderStates {

   public static final Vector4f WHITE = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private static final Identifier MISSING_TEXTURE = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/missingno.png");
   private static final Map<String, RenderType> OBJ_RENDER_TYPES = new HashMap<>();
   private static volatile RenderPipeline additivePipeline;
   private static volatile RenderPipeline subtractivePipeline;

   @SubscribeEvent
   public static void registerPipelines(RegisterRenderPipelinesEvent event) {
      // 原版没有 OBJ 旧版的自定义加色和减色混合 管线需要先交给事件注册才能编译对应着色器
      RenderPipeline additive = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
              .withLocation(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "pipeline/obj_additive"))
              .withShaderDefine("ALPHA_CUTOUT", 0.1F)
              .withShaderDefine("PER_FACE_LIGHTING")
              .withSampler("Sampler1")
              .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE)))
              .withCull(false)
              .build();
      RenderPipeline subtractive = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
              .withLocation(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "pipeline/obj_subtractive"))
              .withShaderDefine("ALPHA_CUTOUT", 0.1F)
              .withShaderDefine("PER_FACE_LIGHTING")
              .withSampler("Sampler1")
              .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ONE_MINUS_SRC_ALPHA)))
              .withCull(false)
              .build();
      event.registerPipeline(additive);
      event.registerPipeline(subtractive);
      additivePipeline = additive;
      subtractivePipeline = subtractive;
   }

   private static RenderType objRenderType(String name, Identifier texture, int blending) {
      RenderPipeline pipeline = switch (blending) {
         case 1 -> additivePipeline;
         case 2 -> subtractivePipeline;
         default -> RenderPipelines.ENTITY_TRANSLUCENT;
      };
      if (pipeline == null) { pipeline = RenderPipelines.ENTITY_TRANSLUCENT; }
      RenderPipeline selected = pipeline;
      String key = name + "|" + blending + "|" + texture;
      return OBJ_RENDER_TYPES.computeIfAbsent(key, ignored -> RenderType.create(name,
              RenderSetup.builder(selected)
                      .withTexture("Sampler0", texture)
                      .useLightmap()
                      .useOverlay()
                      .sortOnUpload()
                      .setOutline(RenderSetup.OutlineProperty.NONE)
                      .createRenderSetup()));
   }

   public static RenderType getObjVBORenderType(int blending, boolean glow) {
      return objRenderType("lm_obj_vbo_" + blending + (glow ? "_glow" : ""), MISSING_TEXTURE, blending);
   }

   public static RenderType entityCutout(Identifier location) {
      return RenderTypes.entityCutout(location);
   }

   public static RenderType getObjRenderType(Identifier texture, int blending, boolean glow) {
      // 旧实现也只在缓存索引里区分 glow 状态本身相同 保持一致
      return objRenderType("lm_obj_translucent_no_cull", texture, blending);
   }

   public static RenderType getObjColorOnlyRenderType(Identifier texture, int blending, boolean glow) {
      // 26.1 着色器和顶点格式绑定在管线上 原版没有不带 UV 的实体管线 暂用同混合方式的贴图管线
      return objRenderType("lm_obj_color_only", texture, blending);
   }

   public static RenderType getObjOutlineRenderType(Identifier texture) {
      return RenderTypes.outline(texture);
   }

   public static RenderType getSpriteRenderType(Identifier texture) {
      return RenderTypes.entityCutout(texture);
   }

   public enum BLEND {
      NORMAL(0),
      ADD(1),
      SUB(2);

      public final int id;

      BLEND(int value) { this.id = value; }

      public int getValue() { return this.id; }
   }
}
