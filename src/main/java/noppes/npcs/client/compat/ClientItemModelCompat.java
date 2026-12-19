package noppes.npcs.client.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
      restoreSpecialBases(assets, definitions);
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
      String sourceModel = readSource("assets/customnpcs/models/item/scripted_item.json");
      String sourceMaterials = readSource("assets/customnpcs/models/item/obj/npcitem.mtl");
      if (sourceModel == null || sourceMaterials == null) {
         if (!Files.exists(definitions.resolve("scripted_item.json"))) {
            LogWriter.error("Missing scripted item OBJ resources; cannot create 26.1 item definition");
         }
         return;
      }
        JsonObject tintedModel = JsonParser.parseString(sourceModel).getAsJsonObject();
        tintedModel.addProperty("mtl_override", CustomNpcs.MODID + ":models/item/obj/npcitem_tinted.mtl");
        // MTL 中 portal 材质虽不被脚本物品使用 但 OBJ 加载器仍会解析全部材质 缺少纹理槽会空指针导致整件物品无法烘焙
        if (tintedModel.has("textures") && tintedModel.get("textures").isJsonObject()) {
            JsonObject textures = tintedModel.getAsJsonObject("textures");
            if (!textures.has("portal") && textures.has("block")) {
                textures.addProperty("portal", textures.get("block").getAsString());
            }
        }
      try {
         // 旧版本生成的辅助文件可能还留在运行目录 每次刷新才能让已有存档用上新的材质索引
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

   private static void restoreSpecialBases(Path assets, Path definitions) {
      File[] files = definitions.toFile().listFiles((dir, name) -> name.endsWith(".json"));
      if (files == null) { return; }
      for (File file : files) {
         String id = file.getName().substring(0, file.getName().length() - 5);
         JsonObject root = readObject(file.toPath());
         if (root == null) { continue; }
         JsonObject model = childObject(root, "model");
         if (model == null || !"minecraft:special".equals(string(model, "type"))) { continue; }
         JsonObject special = childObject(model, "model");
         if (special == null) { continue; }
         String specialType = string(special, "type");
         String portalType = CustomNpcs.MODID + ":portal_item";
         String blockType = CustomNpcs.MODID + ":npc_block_item";
         if (!portalType.equals(specialType) && !blockType.equals(specialType)) { continue; }
         String base = string(model, "base");
         if ("minecraft:item/chest".equals(base)) {
            // 旧生成定义把 special 的 base 固定成原版箱子 丢掉了 imp.dat imh.dat 的 display 这里改回自己的物品模型
            base = CustomNpcs.MODID + ":item/" + id;
            model.addProperty("base", base);
            try {
               write(file.toPath(), GSON.toJson(root));
            }
            catch (IOException e) {
               LogWriter.error("Failed to restore special item definition " + file, e);
               continue;
            }
         }
         String itemPrefix = CustomNpcs.MODID + ":item/";
         if (base == null || !base.startsWith(itemPrefix)) { continue; }
         String modelId = base.substring(itemPrefix.length());
         if (modelId.contains("..")) { continue; }
         Path baseModel = assets.resolve("models/item").resolve(modelId + ".json");
         if (!Files.isRegularFile(baseModel)) {
            // 旧运行目录可能只剩物品定义 用新版模板补回可烘焙的 base
            String template = readSource("assets/customnpcs/data/" + (portalType.equals(specialType) ? "imp.dat" : "imh.dat"));
            if (template == null) { continue; }
            try {
               write(baseModel, template);
            }
            catch (IOException e) {
               LogWriter.error("Failed to restore special item base model " + baseModel, e);
               continue;
            }
         }
         migrateSpecialBaseModel(baseModel);
      }
   }

   private static void migrateSpecialBaseModel(Path modelFile) {
      JsonObject model = readObject(modelFile);
      if (model == null) { return; }
      boolean changed = false;
      String parent = string(model, "parent");
      if ("minecraft:builtin/entity".equals(parent) || "builtin/entity".equals(parent)) {
         // 26.1 没有 builtin/entity 这个模型 去掉失效父模型 其余字段含旧 display 原样保留
         model.remove("parent");
         changed = true;
      }
      JsonObject textures = childObject(model, "textures");
      if (textures == null) {
         textures = new JsonObject();
         model.add("textures", textures);
         changed = true;
      }
      if (!textures.has("particle")) {
         // special 读取 base 的粒子贴图槽 缺了会在烘焙时拖累整个物品模型
         textures.addProperty("particle", "minecraft:block/oak_planks");
         changed = true;
      }
      if (!changed) { return; }
      try {
         write(modelFile, GSON.toJson(model));
      }
      catch (IOException e) {
         LogWriter.error("Failed to migrate special item base model " + modelFile, e);
      }
   }

   private static JsonObject readObject(Path file) {
      try {
         JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
         return parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
      }
      catch (Exception e) {
         LogWriter.error("Failed to read item model JSON " + file, e);
         return null;
      }
   }

   private static JsonObject childObject(JsonObject owner, String key) {
      JsonElement element = owner.get(key);
      return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
   }

   private static String string(JsonObject owner, String key) {
      JsonElement element = owner.get(key);
      if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) { return null; }
      return element.getAsString();
   }

   private static String tintObjMaterials(String source) {
      StringBuilder result = new StringBuilder(source.length() + 160);
      for (String line : source.split("\\R")) {
         String trimmed = line.trim();
         if (trimmed.startsWith("neoforge_TintIndex ") || trimmed.startsWith("forge_TintIndex ")) { continue; }
         result.append(line).append('\n');
         if (trimmed.startsWith("newmtl ")) {
            String material = trimmed.substring("newmtl ".length()).trim();
            // 只有屏幕的 block 材质靠染色表现颜色 木柄底色 彩色芯片和未使用的 portal 都应保持原色
            result.append("neoforge_TintIndex ").append("block".equals(material) ? 0 : -1).append('\n');
         }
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
