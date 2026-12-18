package noppes.npcs.util;

public final class LegacyRenderCompat {

   private LegacyRenderCompat() {
   }

   // 26.1 移除了 RenderSystem 立即状态方法 这里先占位保证编译 实际状态由 RenderPipeline 控制 待 Task 8 按管线重写
   public static void noop(Object... args) {
   }   private static final net.minecraft.client.renderer.MultiBufferSource DUMMY_SOURCE = type -> new com.mojang.blaze3d.vertex.VertexConsumer() {
      @Override public com.mojang.blaze3d.vertex.VertexConsumer addVertex(float x, float y, float z) { return this; }
      @Override public com.mojang.blaze3d.vertex.VertexConsumer setColor(int r, int g, int b, int a) { return this; }
      @Override public com.mojang.blaze3d.vertex.VertexConsumer setColor(int color) { return this; }
      @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv(float u, float v) { return this; }
      @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u, int v) { return this; }
      @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u, int v) { return this; }
      @Override public com.mojang.blaze3d.vertex.VertexConsumer setNormal(float x, float y, float z) { return this; }
      @Override public com.mojang.blaze3d.vertex.VertexConsumer setLineWidth(float width) { return this; }
   };

   // 26.1 GUI 不再提供立即 bufferSource 这里用空实现过渡 仅保证编译 画面待按 RenderState 体系重写
   public static net.minecraft.client.renderer.MultiBufferSource bufferSource() {
      return DUMMY_SOURCE;
   }}
