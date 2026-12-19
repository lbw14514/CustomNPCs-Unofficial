package noppes.npcs.client.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import noppes.npcs.CustomItems;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.items.custom.CustomBow;
import noppes.npcs.items.custom.CustomFishingRod;
import noppes.npcs.items.custom.CustomShield;
import noppes.npcs.shared.common.util.LogWriter;

public final class ClientItemModelCompat {

   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private ClientItemModelCompat() { }

   public static void restore(File packRoot) {
      Path assets = packRoot.toPath().resolve("assets").resolve(CustomNpcs.MODID);
      Path definitions = assets.resolve("items");
      for (ICustomElement element : CustomItems.customitems) {
         if (!(element instanceof Item item)) { continue; }
         Identifier id = BuiltInRegistries.ITEM.getKey(item);
         if (id == null || !CustomNpcs.MODID.equals(id.getNamespace())) { continue; }
         JsonObject definition;
         if (element instanceof CustomBow bow) {
            definition = bowModel(id, bow);
         }
         else if (element instanceof CustomShield) {
            definition = conditionModel("minecraft:using_item", flatModel(modelPath(id)), flatModel(modelPath(id) + "_blocking"));
         }
         else if (element instanceof CustomFishingRod) {
            definition = conditionModel("minecraft:fishing_rod/cast", flatModel(modelPath(id)), flatModel(modelPath(id) + "_cast"));
         }
         else {
            continue;
         }
         writeDefinitionIfAbsent(definitions, id.getPath(), definition);
      }
      restoreMount(definitions);
      restoreScriptedItem(assets, definitions);
   }

   private static String modelPath(Identifier id) {
      return CustomNpcs.MODID + ":item/" + id.getPath();
   }

   private static JsonObject bowModel(Identifier id, CustomBow bow) {
      float configuredSpeed = bow.getSpeed();
      // 异常速度沿用原版 20 刻满蓄 避免把零或无穷大写成无效阈值
      double speed = Float.isFinite(configuredSpeed) && configuredSpeed > 0.0F ? configuredSpeed : 20.0D;
      JsonObject range = new JsonObject();
      range.addProperty("type", "minecraft:range_dispatch");
      range.addProperty("property", "minecraft:use_duration");
      range.addProperty("scale", 1.0D);
      JsonArray entries = new JsonArray();
      entries.add(rangeEntry(0.65D * speed, modelPath(id) + "_pulling_1"));
      entries.add(rangeEntry(0.9D * speed, modelPath(id) + "_pulling_2"));
      range.add("entries", entries);
      range.add("fallback", flatModel(modelPath(id) + "_pulling_0"));
      JsonObject root = conditionModel("minecraft:using_item", flatModel(modelPath(id)), range);
      return root;
   }

   private static JsonObject conditionModel(String property, JsonObject onFalse, JsonObject onTrue) {
      JsonObject model = new JsonObject();
      model.addProperty("type", "minecraft:condition");
      model.addProperty("property", property);
      model.add("on_false", onFalse);
      model.add("on_true", onTrue);
      JsonObject root = new JsonObject();
      root.add("model", model);
      return root;
   }

   private static JsonObject rangeEntry(double threshold, String model) {
      JsonObject entry = new JsonObject();
      entry.addProperty("threshold", threshold);
      entry.add("model", flatModel(model));
      return entry;
   }

   private static JsonObject flatModel(String model) {
      JsonObject item = new JsonObject();
      item.addProperty("type", "minecraft:model");
      item.addProperty("model", model);
      return item;
   }

   private static JsonArray tint(String type) {
      JsonObject source = new JsonObject();
      source.addProperty("type", type);
      JsonArray tints = new JsonArray();
      tints.add(source);
      return tints;
   }

   private static void restoreMount(Path definitions) {
      JsonObject model = flatModel(CustomNpcs.MODID + ":item/npcmounter");
      JsonObject constant = new JsonObject();
      constant.addProperty("type", "minecraft:constant");
      constant.addProperty("value", 0x8B4513);
      JsonArray tints = new JsonArray();
      tints.add(constant);
      model.add("tints", tints);
      JsonObject root = new JsonObject();
      root.add("model", model);
      writeDefinitionIfAbsent(definitions, "npcmounter", root);
   }

   private static void restoreScriptedItem(Path assets, Path definitions) {
      if (Files.exists(definitions.resolve("scripted_item.json"))) { return; }
      String sourceModel = readSource("assets/customnpcs/models/item/scripted_item.json");
      String sourceMaterials = readSource("assets/customnpcs/models/item/obj/npcitem.mtl");
      if (sourceModel == null || sourceMaterials == null) {
         LogWriter.error("Missing scripted item OBJ resources; cannot create 26.1 item definition");
         return;
      }
      JsonObject tintedModel = JsonParser.parseString(sourceModel).getAsJsonObject();
      tintedModel.addProperty("mtl_override", CustomNpcs.MODID + ":models/item/obj/npcitem_tinted.mtl");
      try {
         // 旧 OBJ 材质 tintIndex 全为 -1 无法直接接着色层 旧处理器对可染色面统一返回物品颜色 这里全材质补 0 还原整件染色
         write(assets.resolve("models/item/obj/npcitem_tinted.mtl"), tintObjMaterials(sourceMaterials));
         write(assets.resolve("models/item/scripted_item_tinted.json"), GSON.toJson(tintedModel));
      }
      catch (IOException e) {
         LogWriter.error("Failed to write tinted scripted item resources", e);
         return;
      }
      JsonObject model = flatModel(CustomNpcs.MODID + ":item/scripted_item_tinted");
      model.add("tints", tint(CustomNpcs.MODID + ":scripted_item"));
      JsonObject root = new JsonObject();
      root.add("model", model);
      writeDefinitionIfAbsent(definitions, "scripted_item", root);
   }

   private static String tintObjMaterials(String source) {
      StringBuilder result = new StringBuilder(source.length() + 128);
      for (String line : source.split("\\R")) {
         result.append(line).append('\n');
         if (line.trim().startsWith("newmtl ")) { result.append("neoforge_TintIndex 0\n"); }
      }
      return result.toString();
   }

   private static String readSource(String path) {
      ClassLoader loader = ClientItemModelCompat.class.getClassLoader();
      if (loader == null) { return null; }
      try (InputStream stream = loader.getResourceAsStream(path)) {
         return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      }
      catch (IOException e) {
         LogWriter.error("Failed to read " + path, e);
         return null;
      }
   }

   private static void writeDefinitionIfAbsent(Path definitions, String id, JsonObject definition) {
      Path file = definitions.resolve(id + ".json");
      // 已存在的定义可能由资源包作者按 26.1 格式自行提供 不覆盖
      if (Files.exists(file)) { return; }
      try {
         write(file, GSON.toJson(definition));
      }
      catch (IOException e) {
         LogWriter.error("Failed to write item model definition " + file, e);
      }
   }

   private static void write(Path file, String content) throws IOException {
      Files.createDirectories(file.getParent());
      Files.writeString(file, content, StandardCharsets.UTF_8);
   }
}
