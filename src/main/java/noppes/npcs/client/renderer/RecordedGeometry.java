package noppes.npcs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 旧绘制代码只会在提交阶段外部被调用 顶点已乘过当时的矩阵 回放时用单位姿态避免二次变换。
 */
public final class RecordedGeometry implements MultiBufferSource {
   private final Map<RenderType, List<RecordedVertex>> buffers = new LinkedHashMap<>();

   @Override
   public VertexConsumer getBuffer(RenderType renderType) {
      return new Recorder(buffers.computeIfAbsent(renderType, key -> new ArrayList<>()));
   }

   public void submit(SubmitNodeCollector collector) {
      for (Map.Entry<RenderType, List<RecordedVertex>> entry : buffers.entrySet()) {
         List<RecordedVertex> vertices = entry.getValue();
         if (vertices.isEmpty()) { continue; }
         collector.submitCustomGeometry(new PoseStack(), entry.getKey(), (pose, buffer) -> {
            for (RecordedVertex vertex : vertices) { vertex.writeTo(buffer); }
         });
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
         if (current != null) {
            current.u = u;
            current.v = v;
         }
         return this;
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         if (current != null) {
            current.uv1u = u;
            current.uv1v = v;
         }
         return this;
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         if (current != null) {
            current.uv2u = u;
            current.uv2v = v;
         }
         return this;
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         if (current != null) {
            current.nx = x;
            current.ny = y;
            current.nz = z;
         }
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
}
