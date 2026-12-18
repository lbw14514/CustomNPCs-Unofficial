package noppes.npcs.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import com.mojang.serialization.JsonOps;

public final class ComponentJson {

   private ComponentJson() {
   }

   public static String toJson(Component component) {
      if (component == null) { return ""; }
      return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, component)
            .result().map(JsonElement::toString).orElse("");
   }

   public static MutableComponent fromJson(String json) {
      if (json == null || json.isEmpty()) { return Component.empty(); }
      try {
         Component parsed = ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
               .result().orElse(null);
         if (parsed != null) { return parsed.copy(); }
      } catch (Exception ignored) {
      }
      return Component.literal(json);
   }
}
