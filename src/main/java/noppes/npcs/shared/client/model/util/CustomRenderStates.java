package noppes.npcs.shared.client.model.util;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;

public class CustomRenderStates {

   public static final Vector4f WHITE = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);

   // 2026-12-19 26.1 移除了 RenderStateShard CompositeState 旧 RenderType.create 与 ShaderInstance
   // 旧 OBJ 渲染类型依赖的自定义管线状态待按新 RenderPipeline 重写 这里先返回 null 占位
   public static RenderType getObjVBORenderType(int blending, boolean glow) { return null; }

   public static RenderType entityCutout(Identifier location) { return null; }

   public static RenderType getObjRenderType(Identifier texture, int blending, boolean glow) { return null; }

   public static RenderType getObjColorOnlyRenderType(Identifier texture, int blending, boolean glow) { return null; }

   public static RenderType getObjOutlineRenderType(Identifier texture) { return null; }

   public static RenderType getSpriteRenderType(Identifier texture) { return null; }

   public enum BLEND {
      NORMAL(0),
      ADD(1),
      SUB(2);

      public final int id;

      BLEND(int value) { this.id = value; }

      public int getValue() { return this.id; }
   }
}
