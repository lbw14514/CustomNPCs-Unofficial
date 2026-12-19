package noppes.npcs.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;

// 2026-12-19 IPoseStackMixin 停用 PoseStack 没有公开深度查询 反射 lastIndex 得到当前深度
public final class PoseStackCompat {
   private static final Field LAST_INDEX = find();

   private PoseStackCompat() {}

   private static Field find() {
      try {
         Field f = PoseStack.class.getDeclaredField("lastIndex");
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("PoseStack.lastIndex missing", e);
      }
   }

   public static int depth(PoseStack stack) {
      try {
         return stack == null ? 0 : LAST_INDEX.getInt(stack) + 1;
      } catch (Exception e) {
         return 0;
      }
   }
}
