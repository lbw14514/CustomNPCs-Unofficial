package noppes.npcs.api.wrapper.data;

import java.util.Locale;
import net.minecraft.resources.Identifier;

public final class AttributeHelper {

   private AttributeHelper() {
   }

   // 26.1 AttributeModifier 只保留 Identifier 没有独立 name 把旧 uuidOrName 字符串稳定映射为 id
   public static Identifier toModifierId(String name) {
      if (name == null) { return Identifier.fromNamespaceAndPath("customnpcs", "unknown"); }
      try {
         return Identifier.parse(name);
      }
      catch (Exception ignored) {
         String path = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
         if (path.isEmpty()) { path = "unknown"; }
         return Identifier.fromNamespaceAndPath("customnpcs", path);
      }
   }
}
