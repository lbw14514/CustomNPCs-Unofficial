package noppes.npcs.util;

public final class LegacyRenderCompat {

   private LegacyRenderCompat() {
   }

   // 26.1 移除了 RenderSystem 立即状态方法 这里先占位保证编译 实际状态由 RenderPipeline 控制 待 Task 8 按管线重写
   public static void noop(Object... args) {
   }
}
