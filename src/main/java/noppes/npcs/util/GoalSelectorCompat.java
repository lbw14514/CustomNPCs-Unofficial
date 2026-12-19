package noppes.npcs.util;

import java.lang.reflect.Field;
import net.minecraft.world.entity.ai.goal.GoalSelector;

// 2026-12-19 IGoalSelectorMixin 停用 GoalSelector 锁定与禁用标记仍是私有字段 反射清空
public final class GoalSelectorCompat {
   private static final Field LOCKED = find("lockedFlags");
   private static final Field DISABLED = find("disabledFlags");

   private GoalSelectorCompat() {}

   private static Field find(String name) {
      try {
         Field f = GoalSelector.class.getDeclaredField(name);
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("GoalSelector field missing: " + name, e);
      }
   }

   public static void clearLockedAndDisabled(GoalSelector selector) {
      try {
         ((java.util.Map<?, ?>) LOCKED.get(selector)).clear();
         ((java.util.Set<?>) DISABLED.get(selector)).clear();
      } catch (Exception e) {
         throw new IllegalStateException("Cannot clear GoalSelector flags", e);
      }
   }
}
