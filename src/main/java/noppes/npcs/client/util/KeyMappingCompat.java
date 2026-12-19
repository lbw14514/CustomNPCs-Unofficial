package noppes.npcs.client.util;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.neoforge.client.settings.KeyMappingLookup;

// 2026-12-19 IKeyMappingMixin 停用 KeyMapping 的静态表与名称字段仍是私有的 反射访问替代
public final class KeyMappingCompat {
   private static final Set<String> CATEGORIES = new HashSet<>();
   private static final Field ALL = find("ALL");
   private static final Field MAP = find("MAP");
   private static final Field NAME = find("name");
   private static final Field KEY = find("key");
   private static final Field DEFAULT_KEY = find("defaultKey");

   private KeyMappingCompat() {}

   private static Field find(String name) {
      try {
         Field f = KeyMapping.class.getDeclaredField(name);
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("KeyMapping field missing: " + name, e);
      }
   }

   @SuppressWarnings("unchecked")
   public static Map<String, KeyMapping> getAll() {
      try { return (Map<String, KeyMapping>) ALL.get(null); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   public static KeyMappingLookup getMap() {
      try { return (KeyMappingLookup) MAP.get(null); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   public static Set<String> getCategories() { return CATEGORIES; }

   public static String getName(Object parent) {
      try { return (String) NAME.get((KeyMapping) parent); } catch (Exception e) { return ""; }
   }

   public static InputConstants.Key getKey(Object parent) {
      try { return (InputConstants.Key) KEY.get((KeyMapping) parent); } catch (Exception e) { return InputConstants.UNKNOWN; }
   }

   public static void setKey(Object parent, InputConstants.Key key) {
      try { KEY.set((KeyMapping) parent, key); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   public static void setDefaultKey(Object parent, InputConstants.Key key) {
      try { DEFAULT_KEY.set((KeyMapping) parent, key); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   public static void setName(Object parent, String name) {
      try { NAME.set((KeyMapping) parent, name); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   // 26.1 分类是不变 KeyMapping.Category 无法用字符串赋值 旧兼容实现就是空操作
   public static void setCategory(Object parent, String category) { }
}
