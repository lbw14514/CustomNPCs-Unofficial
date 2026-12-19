package noppes.npcs.util;

import java.lang.reflect.Method;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.HangingEntity;

// 2026-12-19 IHangingEntityMixin 停用 setDirection 是 protected 改为反射调用
public final class HangingEntityCompat {
   private static final Method SET_DIRECTION = find();

   private HangingEntityCompat() {}

   private static Method find() {
      try {
         Method method = HangingEntity.class.getDeclaredMethod("setDirection", Direction.class);
         method.setAccessible(true);
         return method;
      } catch (Exception e) {
         throw new IllegalStateException("HangingEntity.setDirection missing", e);
      }
   }

   public static void setDirection(HangingEntity entity, Direction direction) {
      try {
         SET_DIRECTION.invoke(entity, direction);
      } catch (Exception e) {
         throw new IllegalStateException("Cannot set hanging direction", e);
      }
   }
}
