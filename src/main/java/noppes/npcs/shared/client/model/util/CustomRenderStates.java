package noppes.npcs.shared.client.model.util;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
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
   // 无 map_Kd 材质和旧 VBO 路径没有可采样的贴图 用运行时生成的纯白纹理保留顶点色
   public static final Identifier WHITE_TEXTURE = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/obj_white.png");
   private static final Map<String, RenderType> OBJ_RENDER_TYPES = new HashMap<>();
   private static volatile RenderPipeline additivePipeline;
   private static volatile RenderPipeline subtractivePipeline;
   private static volatile RenderPipeline opaquePipeline;
   private static volatile RenderPipeline colorNormalPipeline;
   private static volatile RenderPipeline colorAdditivePipeline;
   private static volatile RenderPipeline colorSubtractivePipeline;
   private static volatile boolean whiteTextureRegistered;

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
      // 脚本关闭混合时沿用实体着色器与逐面光照 只去掉混合目标 否则透明像素仍会叠色
      RenderPipeline opaque = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
              .withLocation(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "pipeline/obj_opaque"))
              .withShaderDefine("ALPHA_CUTOUT", 0.1F)
              .withShaderDefine("PER_FACE_LIGHTING")
              .withSampler("Sampler1")
              .withCull(false)
              .build();
      // 26.1 顶点格式绑在管线上 颜色专用类型改用不采样贴图的 position_color 顶点色管线近似
      RenderPipeline colorNormal = colorOnlyPipeline("pipeline/obj_color_only", BlendFunction.TRANSLUCENT);
      RenderPipeline colorAdditive = colorOnlyPipeline("pipeline/obj_color_only_additive", new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE));
      RenderPipeline colorSubtractive = colorOnlyPipeline("pipeline/obj_color_only_subtractive", new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ONE_MINUS_SRC_ALPHA));
      event.registerPipeline(additive);
      event.registerPipeline(subtractive);
      event.registerPipeline(opaque);
      event.registerPipeline(colorNormal);
      event.registerPipeline(colorAdditive);
      event.registerPipeline(colorSubtractive);
      additivePipeline = additive;
      subtractivePipeline = subtractive;
      opaquePipeline = opaque;
      colorNormalPipeline = colorNormal;
      colorAdditivePipeline = colorAdditive;
      colorSubtractivePipeline = colorSubtractive;
   }

   private static RenderPipeline colorOnlyPipeline(String path, BlendFunction blend) {
      return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
              .withLocation(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, path))
              .withVertexShader("core/position_color")
              .withFragmentShader("core/position_color")
              .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
              .withColorTargetState(new ColorTargetState(blend))
              .withDepthStencilState(DepthStencilState.DEFAULT)
              .withCull(false)
              .build();
   }

   public static Identifier getWhiteTexture() {
      if (!whiteTextureRegistered) {
         synchronized (CustomRenderStates.class) {
            if (!whiteTextureRegistered) {
               NativeImage pixels = new NativeImage(1, 1, false);
               pixels.setPixel(0, 0, 0xFFFFFFFF);
               Minecraft.getInstance().getTextureManager().register(WHITE_TEXTURE,
                       new DynamicTexture(() -> "customnpcs obj white", pixels));
               whiteTextureRegistered = true;
            }
         }
      }
      return WHITE_TEXTURE;
   }

   private static RenderPipeline objPipeline(int blending) {
      RenderPipeline pipeline = switch (blending) {
         case 1 -> additivePipeline;
         case 2 -> subtractivePipeline;
         default -> RenderPipelines.ENTITY_TRANSLUCENT;
      };
      return pipeline == null ? RenderPipelines.ENTITY_TRANSLUCENT : pipeline;
   }

   private static RenderType objRenderType(String name, Identifier texture, int blending) {
      RenderPipeline selected = objPipeline(blending);
      String key = name + "|" + blending + "|" + selected.getLocation() + "|" + texture;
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
      // 旧 VBO 类型自身不绑定贴图 用纯白纹理让顶点色原样通过 不再采到 missingno 花纹
      return objRenderType("lm_obj_vbo_" + blending + (glow ? "_glow" : ""), getWhiteTexture(), blending);
   }

   public static RenderType entityCutout(Identifier location) {
      return RenderTypes.entityCutout(location);
   }

   public static RenderType getObjRenderType(Identifier texture, int blending, boolean glow) {
      // 旧实现也只在缓存索引里区分 glow 状态本身相同 保持一致
      return objRenderType("lm_obj_translucent_no_cull", texture, blending);
   }

   public static RenderType getObjOpaqueRenderType(Identifier texture) {
      RenderPipeline pipeline = opaquePipeline;
      // 管线事件尚未注册时退回原版不透明实体管线 至少不产生混合
      RenderPipeline selected = pipeline == null ? RenderPipelines.ENTITY_SOLID : pipeline;
      String key = "lm_obj_opaque_no_cull|" + selected.getLocation() + "|" + texture;
      return OBJ_RENDER_TYPES.computeIfAbsent(key, ignored -> RenderType.create("lm_obj_opaque_no_cull",
              RenderSetup.builder(selected)
                      .withTexture("Sampler0", texture)
                      .useLightmap()
                      .useOverlay()
                      .sortOnUpload()
                      .setOutline(RenderSetup.OutlineProperty.NONE)
                      .createRenderSetup()));
   }

   public static RenderType getObjColorOnlyRenderType(Identifier texture, int blending, boolean glow) {
      RenderPipeline pipeline = switch (blending) {
         case 1 -> colorAdditivePipeline;
         case 2 -> colorSubtractivePipeline;
         default -> colorNormalPipeline;
      };
      // 管线事件尚未注册时退回原版无纹理顶点色管线
      RenderPipeline selected = pipeline == null ? RenderPipelines.DEBUG_QUADS : pipeline;
      String name = "lm_obj_color_only_" + blending + (glow ? "_glow" : "");
      String key = name + "|" + selected.getLocation() + "|" + texture;
      return OBJ_RENDER_TYPES.computeIfAbsent(key, ignored -> RenderType.create(name,
              RenderSetup.builder(selected)
                      .sortOnUpload()
                      .setOutline(RenderSetup.OutlineProperty.NONE)
                      .createRenderSetup()));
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
