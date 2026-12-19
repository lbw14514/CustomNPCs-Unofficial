package noppes.npcs.client.util;

import java.lang.reflect.Field;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;

// 2026-12-19 IMouseHandlerMixin 已停用 26.1 MouseHandler 字段仍是私有的 反射读取避免直接引用 mixin 保留包
public final class MouseCompat {
   private static final Field ACTIVE_BUTTON = find("activeButton");
   private static final Field XPOS = find("xpos");
   private static final Field YPOS = find("ypos");
   private static final Field GRABBED = find("mouseGrabbed");
   private final MouseHandler handler;

   private MouseCompat(MouseHandler handler) { this.handler = handler; }

   public static MouseCompat of(MouseHandler handler) { return new MouseCompat(handler); }

   private static Field find(String name) {
      try {
         Field f = MouseHandler.class.getDeclaredField(name);
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("MouseHandler field missing: " + name, e);
      }
   }

   public int getActiveButton() { return activeButton(handler); }

   public static int activeButton(MouseHandler handler) {
      if (handler == null) { return -1; }
      try {
         Object info = ACTIVE_BUTTON.get(handler);
         return info instanceof MouseButtonInfo button ? button.button() : -1;
      } catch (Exception e) {
         return -1;
      }
   }

   public void setGrabbed(boolean value) {
      try { GRABBED.setBoolean(handler, value); } catch (Exception ignored) { }
   }

   public void setX(double value) {
      try { XPOS.setDouble(handler, value); } catch (Exception ignored) { }
   }

   public void setY(double value) {
      try { YPOS.setDouble(handler, value); } catch (Exception ignored) { }
   }
}
