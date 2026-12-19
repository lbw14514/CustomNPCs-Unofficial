package noppes.npcs.shared.client.model.util;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import noppes.npcs.shared.common.util.NopVector2i;
import org.joml.Matrix4f;

public class BatchRenderer {

   public static RenderType lastType = null;
   private static final BatchRenderer instance = new BatchRenderer();

   public static BatchRenderer getInstance() { return instance; }

   // 2026-12-19 26.1 旧 ShaderInstance Uniform 与 RenderSystem.drawElements 立即绘制管线已移除
   // 批量绘制待按新的提交渲染管线重写 这里只保留签名 不排队也不绘制
   public void add(RenderType renderType, Identifier resource, int id, VertexFormat format, Matrix4f matrix, int vertexCount, NopVector2i texPos, int light, int overlay, float red, float green, float blue, float alpha) {
   }

   public void draw() {
   }

   public static Matrix4f createTranslateMatrix(float x, float y, float z) {
      Matrix4f matrix4f = new Matrix4f();
      matrix4f.m00(1.0F);
      matrix4f.m11(1.0F);
      matrix4f.m22(1.0F);
      matrix4f.m33(1.0F);
      matrix4f.m03(x);
      matrix4f.m13(y);
      matrix4f.m23(z);
      return matrix4f;
   }
}
