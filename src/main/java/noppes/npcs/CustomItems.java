package noppes.npcs;

import net.minecraft.sounds.SoundEvents;

import net.minecraft.tags.BlockTags;

import noppes.npcs.util.StackNbt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.flag.FeatureFlag;
import net.minecraft.world.flag.FeatureFlagRegistry;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.fluids.CustomFluid;
import noppes.npcs.items.*;
import noppes.npcs.items.custom.*;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.ModData;
import noppes.npcs.util.NBTJsonUtil;
import noppes.npcs.util.Util;
import noppes.npcs.util.ValueUtil;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.io.File;
import java.util.*;

@EventBusSubscriber(modid = CustomNpcs.MODID)
public class CustomItems {

   public static ItemNpcWand wand;
   public static ItemNpcCloner cloner;
   public static ItemNpcScripter scripter;
   public static ItemNpcMovingPath moving;
   public static ItemMounter mount;
   public static ItemTeleporter teleporter;
   public static ItemScripted scripted_item;
   public static ItemNbtBook nbt_book;
   public static ItemSoulstoneEmpty soulstoneEmpty;
   public static ItemSoulstoneFilled soulstoneFull;
   // New from Unofficial (BetaZavr)
   public static ItemBoundary npcboundary;
   public static ItemBuilder npcbuilder;
   public static ItemRemover npcremover;
   public static ItemPlacer npcplacer;
   public static ItemReplacer npcreplacer;
   public static ItemSaver npcsaver;
   // custom
   public static List<ICustomElement> customitems = new ArrayList<>();
   public static CompoundTag registryNbt;
   private static String registryItemLocation;

   @SubscribeEvent
   public static void registerItems(RegisterEvent event) {
      if (event.getRegistryKey() == net.minecraft.core.registries.Registries.ITEM && event.getRegistry() != null) {
         CustomNpcs.debugData.start("Mod");
         // mod block items
         registrate(event, CustomNpcs.MODID + ":npcredstoneblock", CustomBlocks.redstone_item = createItem(CustomBlocks.redstone));
         registrate(event, CustomNpcs.MODID + ":npcmailbox", CustomBlocks.mailbox_item = createItem(CustomBlocks.mailbox));
         registrate(event, CustomNpcs.MODID + ":npcmailbox2", CustomBlocks.mailbox2_item = createItem(CustomBlocks.mailbox2));
         registrate(event, CustomNpcs.MODID + ":npcmailbox3", CustomBlocks.mailbox3_item = createItem(CustomBlocks.mailbox3));
         registrate(event, CustomNpcs.MODID + ":npcwaypoint", CustomBlocks.waypoint_item = createItem(CustomBlocks.waypoint));
         registrate(event, CustomNpcs.MODID + ":npcborder", CustomBlocks.border_item = createItem(CustomBlocks.border));
         registrate(event, CustomNpcs.MODID + ":npcscripted", CustomBlocks.scripted_item = createItem(CustomBlocks.scripted));
         registrate(event, CustomNpcs.MODID + ":npcscripteddoortool", CustomBlocks.scripted_door_item = new ItemScriptedDoor(CustomBlocks.scripted_door));
         registrate(event, CustomNpcs.MODID + ":npcbuilderblock", CustomBlocks.builder_item = createItem(CustomBlocks.builder));
         registrate(event, CustomNpcs.MODID + ":npccopyblock", CustomBlocks.copy_item = createItem(CustomBlocks.copy));
         registrate(event, CustomNpcs.MODID + ":npccarpentybench", CustomBlocks.carpenty_item = createItem(CustomBlocks.carpenty));
         // mod items
         registrate(event, CustomNpcs.MODID + ":npcwand", wand = new ItemNpcWand());
         registrate(event, CustomNpcs.MODID + ":npcmobcloner", cloner = new ItemNpcCloner());
         registrate(event, CustomNpcs.MODID + ":npcscripter", scripter = new ItemNpcScripter());
         registrate(event, CustomNpcs.MODID + ":npcmovingpath", moving = new ItemNpcMovingPath());
         registrate(event, CustomNpcs.MODID + ":npcmounter", mount = new ItemMounter());
         registrate(event, CustomNpcs.MODID + ":npcteleporter", teleporter = new ItemTeleporter());
         registrate(event, CustomNpcs.MODID + ":npcsoulstoneempty", soulstoneEmpty = new ItemSoulstoneEmpty());
         registrate(event, CustomNpcs.MODID + ":npcsoulstonefilled", soulstoneFull = new ItemSoulstoneFilled());
         registrate(event, CustomNpcs.MODID + ":scripted_item", scripted_item = new ItemScripted((new Properties()).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath("customnpcs", "scripted_item"))).stacksTo(1)));
         registrate(event, CustomNpcs.MODID + ":nbt_book", nbt_book = new ItemNbtBook());
         // New from Unofficial (BetaZavr)
         registrate(event, CustomNpcs.MODID + ":npcboundary", npcboundary = new ItemBoundary());
         registrate(event, CustomNpcs.MODID + ":npcbuilder", npcbuilder = new ItemBuilder());
         registrate(event, CustomNpcs.MODID + ":npcremover", npcremover = new ItemRemover());
         registrate(event, CustomNpcs.MODID + ":npcplacer", npcplacer = new ItemPlacer());
         registrate(event, CustomNpcs.MODID + ":npcreplacer", npcreplacer = new ItemReplacer());
         registrate(event, CustomNpcs.MODID + ":npcsaver", npcsaver = new ItemSaver());

         List<String> names = new ArrayList<>();
         // mod block items
         names.add(CustomNpcs.MODID + ":npcredstoneblock");
         names.add(CustomNpcs.MODID + ":npcmailbox");
         names.add(CustomNpcs.MODID + ":npcmailbox2");
         names.add(CustomNpcs.MODID + ":npcmailbox3");
         names.add(CustomNpcs.MODID + ":npcwaypoint");
         names.add(CustomNpcs.MODID + ":npcborder");
         names.add(CustomNpcs.MODID + ":npcscripted");
         names.add(CustomNpcs.MODID + ":npcscripteddoortool");
         names.add(CustomNpcs.MODID + ":npcbuilderblock");
         names.add(CustomNpcs.MODID + ":npccopyblock");
         names.add(CustomNpcs.MODID + ":npccarpentybench");
         // mod items
         names.add(CustomNpcs.MODID + ":npcwand");
         names.add(CustomNpcs.MODID + ":npcmobcloner");
         names.add(CustomNpcs.MODID + ":npcscripter");
         names.add(CustomNpcs.MODID + ":npcmovingpath");
         names.add(CustomNpcs.MODID + ":npcmounter");
         names.add(CustomNpcs.MODID + ":npcteleporter");
         names.add(CustomNpcs.MODID + ":npcsoulstoneempty");
         names.add(CustomNpcs.MODID + ":npcsoulstonefilled");
         names.add(CustomNpcs.MODID + ":scripted_item");
         names.add(CustomNpcs.MODID + ":nbt_book");
         names.add(CustomNpcs.MODID + ":npcboundary");
         names.add(CustomNpcs.MODID + ":npcbuilder");
         names.add(CustomNpcs.MODID + ":npcremover");
         names.add(CustomNpcs.MODID + ":npcplacer");
         names.add(CustomNpcs.MODID + ":npcreplacer");
         names.add(CustomNpcs.MODID + ":npcsaver");

         // Custom Items
         File itemsFile = new File(CustomNpcs.Dir, "custom_items.js");
         CompoundTag nbtItems = getItemsNbt(itemsFile);
         boolean resave = nbtItems.getBooleanOr("resave", false);
         nbtItems.remove("resave");

         for (int i = 0; i < nbtItems.getListOrEmpty("Items").size(); i++) {
            CompoundTag nbtItem = nbtItems.getListOrEmpty("Items").getCompoundOrEmpty(i);
            if (!nbtItem.contains("RegistryName") || !nbtItem.contains("ItemType")
                    || nbtItem.getStringOr("RegistryName", "").isEmpty() || nbtItem.getByteOr("ItemType", (byte) 0) < (byte) 0
                    || nbtItem.getByteOr("ItemType", (byte) 0) > (byte) 8) {
               LogWriter.error("Attempt to load item pos: " + i + "; name: \"" + nbtItem.getStringOr("RegistryName", "") + "\" - failed");
               continue;
            }
            String preName = nbtItem.getStringOr("RegistryName", "");
            String name = NoppesUtilServer.validPath(preName);
            if (!preName.equals(name)) {
               nbtItem.putString("RegistryName", name);
               resave = true;
            }
            if (nbtItem.contains("CollectionBlocks")) {
               ListTag list = nbtItem.getListOrEmpty("CollectionBlocks");
               for (int j = 0; j < list.size(); j++) {
                  CompoundTag nbt = list.getCompoundOrEmpty(j);
                  if (nbt.contains("Name")) {
                     String n = nbt.getStringOr("Name", "");
                     String v = NoppesUtilServer.validPath(n);
                     if (!n.equals(v)) {
                        nbt.putString("Name", v);
                        resave = true;
                     }
                  }
               }
            }
            if (nbtItem.contains("CollectionBlockTags")) {
               ListTag list = nbtItem.getListOrEmpty("CollectionBlockTags");
               for (int j = 0; j < list.size(); j++) {
                  CompoundTag nbt = list.getCompoundOrEmpty(j);
                  if (nbt.contains("Name")) {
                     String n = nbt.getStringOr("Name", "");
                     String v = NoppesUtilServer.validPath(n);
                     if (!n.equals(v)) {
                        nbt.putString("Name", v);
                        resave = true;
                     }
                  }
               }
            }
            String location = CustomNpcs.MODID + ":custom_" + name;
            registryItemLocation = location;
            registryNbt = nbtItem;
            switch (nbtItem.getByteOr("ItemType", (byte) 0)) {
               case (byte) 1: {
                  registryItem(location, new CustomWeapon(getTier(nbtItem), getProperty(nbtItem), nbtItem), names,
                          nbtItem.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Weapon
               case (byte) 2: {
                  ToolMaterial tier = getTier(nbtItem);
                  Properties property = getProperty(nbtItem);
                  Item item = switch (nbtItem.getStringOr("ToolClass", "").toLowerCase()) {
                     case "axe" -> new CustomAxe(tier, property, nbtItem);
                     case "hoe" -> new CustomHoe(tier, property, nbtItem);
                     case "shovel" -> new CustomShovel(tier, property, nbtItem);
                     default -> new CustomPickaxe(tier, property, nbtItem);
                  };
                  registryItem(location, item, names, nbtItem.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Tool
               case (byte) 3: {
                  //Items.IRON_BOOTS
                  /*ArmorMaterial mat = CustomArmor.getMaterialArmor(nbtItem.getString("Material"));
                  for (int a = 0; a < nbtItem.getList("EquipmentSlots", 10).size(); a++) {
                     CompoundTag part = nbtItem.getList("EquipmentSlots", 8).getCompound(a);
                     ArmorItem.Type itemType = CustomArmor.getSlotEquipment(part.getString("Slot"));
                     registryItem(location + "_" + itemType.getName().toLowerCase(),
                             new CustomArmor(mat, itemType, getProperty(nbtItem),
                                     ValueUtil.correctInt(part.getInt("MaxStackDamage"), 0, Integer.MAX_VALUE),
                                     ValueUtil.correctInt(part.getInt("Defense"), 0, Integer.MAX_VALUE),
                                     ValueUtil.correctInt(part.getInt("Enchantability"), 0, Integer.MAX_VALUE),
                                     ValueUtil.correctFloat(part.getFloat("Toughness"), 0.0f, Float.MAX_VALUE),
                                     ValueUtil.correctFloat(part.getFloat("KnockbackResistance"), 0.0f, Float.MAX_VALUE), nbtItem),
                             names, nbtItem.getBoolean("CreateDefaultFiles"), event);
                  }*/
                  break;
               } // Armor
               case (byte) 4: {
                  registryItem(location, new CustomShield(getProperty(nbtItem), nbtItem), names,
                          nbtItem.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Shield
               case (byte) 5: {
                  registryItem(location, new CustomBow(getProperty(nbtItem), nbtItem), names,
                          nbtItem.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Bow
               case (byte) 6: {
                  if (!nbtItem.contains("FoodData")) {
                     nbtItem.put("FoodData", new CompoundTag());
                     resave = true;
                  }
                  registryItem(location, new CustomFood(getProperty(nbtItem), nbtItem), names,
                          nbtItem.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Food
               case (byte) 7: continue; // Potion
               case (byte) 8: {
                  registryItem(location, new CustomFishingRod(getProperty(nbtItem), nbtItem), names,
                          nbtItem.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Fishing Rod
               default: {
                  if (nbtItem.getByteOr("ItemType", (byte) 0) == 0) {
                     if (nbtItem.contains("FoodData")) {
                        nbtItem.remove("FoodData");
                        resave = true;
                     }
                     registryItem(location, new CustomItem(getProperty(nbtItem), nbtItem), names,
                             nbtItem.getBooleanOr("CreateDefaultFiles", false), event);
                  }
                  break;
               } // 0: Simple
            }
            if (nbtItem.getBooleanOr("CreateDefaultFiles", false)) {
               nbtItem.remove("CreateDefaultFiles");
               resave = true;
            }
         }
         registryNbt = null;
         if (resave) { Util.instance.saveFile(itemsFile, nbtItems); }
         // Custom Blocks
         for (Map.Entry<ICustomElement, Item> entry : CustomBlocks.customblocks.entrySet()) {
            if (entry.getValue() != null) {
               String location = CustomNpcs.MODID + ":custom_" + entry.getKey().getCustomName();
               if (!names.contains(location)) {
                  names.add(location);
                  registrate(event, location, entry.getValue());
               }
            }
         }
         // custom fluids
         for (Map.Entry<String, ICustomElement> entry : CustomBlocks.customfluid.entrySet()) {
            if (entry.getValue() instanceof CustomFluid fluid) {
               if (fluid.getBucket() instanceof BucketItem bucket) {
                  registrate(event, entry.getKey().replace("fluid_", "") + "_bucket", bucket);
               }
               if (fluid.getBottle() instanceof CustomBottleItem bottle) {
                  registrate(event, entry.getKey().replace("fluid_", "") + "_bottle", bottle);
               }
            }
         }
         // Sorting:
         customitems.sort(Comparator.comparing(ICustomElement::getElementType)
                 .thenComparing(ICustomElement::getCustomName));
         CustomNpcs.debugData.end("Mod");
      }
   }

   public static CompoundTag getItemsNbt(File file) {
      CompoundTag nbtInFile = new CompoundTag();
      CompoundTag compound = ModData.getExampleItems().copy();
      try {
         if (file.exists()) { nbtInFile = NBTJsonUtil.LoadFile(file); }
      }
      catch (Exception e) { LogWriter.error("Try Load " + file.getName() + ": ", e); }

      List<String> names = new ArrayList<>();
      ListTag listInFile = nbtInFile.getListOrEmpty("Items");
      ListTag listItems = compound.getListOrEmpty("Items");
      ListTag exampleItems = listItems.copy();
      boolean resave = false;
      for (int i = 0; i < listInFile.size(); i++) {
         CompoundTag nbtItem = listInFile.getCompoundOrEmpty(i);
         String name = nbtItem.getStringOr("RegistryName", "");
         boolean isExample = false;
         for (int j = 0; j < exampleItems.size(); j++) {
            if (name.equals(exampleItems.getCompoundOrEmpty(j).getStringOr("RegistryName", ""))) {
               isExample = true;
               break;
            }
         }
         if (names.contains(name)) {
            if (isExample) {
               name = name.replace("example", "custom");
               isExample = false;
            }
            while (names.contains(name)) { name += "_"; }
            nbtItem.putString("RegistryName", name);
            resave = true;
         }
         names.add(name);
         if (!isExample) { listItems.add(nbtItem); }
      }
      compound.putBoolean("resave", resave);
      return compound;
   }

   @SuppressWarnings("deprecation")
   // 2026-12-19 26.1 ToolMaterial 只用标签表达修复材料 覆盖 Properties.repairable 把 Tier.RepairItem 单件材料替换为精确 Repairable 组件
   private static final class SingleRepairProperties extends Properties {
      private final Item repairItem;
      SingleRepairProperties(Item repairItemIn) { repairItem = repairItemIn; }
      @Override public Properties repairable(net.minecraft.tags.TagKey<Item> ignored) { return super.repairable(repairItem); }
   }

   private static Item getTierRepairItem(CompoundTag nbtItem) {
      String id = nbtItem.getCompoundOrEmpty("Tier").getCompoundOrEmpty("RepairItem").getStringOr("id", "");
      if (id.isEmpty()) { return null; }
      Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
      return item == null || item == Items.AIR ? null : item;
   }

   private static Properties getProperty(CompoundTag nbtItem) {
      Item singleRepair = getTierRepairItem(nbtItem);
      Properties properties = singleRepair == null ? new Properties() : new SingleRepairProperties(singleRepair);
      CompoundTag nbtProperties = nbtItem.getCompoundOrEmpty("Properties");
      if (nbtProperties.contains("MaxStackDamage")) { properties.durability(nbtProperties.getIntOr("MaxStackDamage", 0)); }
      else { properties.stacksTo(nbtProperties.contains("MaxStackSize") ? nbtProperties.getIntOr("MaxStackSize", 0) : 64); }
      if (nbtProperties.contains("Rarity")) {
         properties.rarity(switch (nbtProperties.getStringOr("Rarity", "").toLowerCase()) {
            case "uncommon" -> Rarity.UNCOMMON;
            case "rare" -> Rarity.RARE;
            case "epic" -> Rarity.EPIC;
            default -> Rarity.COMMON;
         });
      }
      if (nbtProperties.contains("FireResistant") && nbtProperties.getBooleanOr("FireResistant", false)) { properties.fireResistant(); }
            if (nbtProperties.contains("RepairItem")) {
         Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(nbtProperties.getStringOr("RepairItem", "")));
         if (item != null) { properties.craftRemainder(item); }
      }

      if (nbtProperties.contains("requiredFeatures")) {
         ListTag list = nbtProperties.getListOrEmpty("requiredFeatures");
         List<FeatureFlag> featureFlags = new ArrayList<>();
         for (int i = 0; i < list.size(); i++) {
            CompoundTag nbt = list.getCompoundOrEmpty(i);
            if (nbt.contains("UniverseId") && nbt.contains("Name")) {
               FeatureFlagRegistry.Builder b = new FeatureFlagRegistry.Builder(nbt.getStringOr("UniverseId", ""));
               featureFlags.add(b.create(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, nbt.getStringOr("Name", ""))));
            }
         }
         if (!featureFlags.isEmpty()) { properties.requiredFeatures(featureFlags.toArray(new FeatureFlag[0])); }
      }

      if (nbtProperties.contains("FoodData")) {
         CompoundTag food = nbtProperties.getCompoundOrEmpty("FoodData");
         FoodProperties.Builder builder = new FoodProperties.Builder();
         builder.nutrition(food.contains("Nutrition") ? food.getIntOr("Nutrition", 0) : 3);
         builder.saturationModifier(food.contains("Saturation") ? food.getFloatOr("Saturation", 0.0f) : 0.3f);
         if (food.contains("AlwaysEdible") && food.getBooleanOr("AlwaysEdible", false)) { builder.alwaysEdible(); }
         List<net.minecraft.world.item.consume_effects.ConsumeEffect> consumeEffects = new ArrayList<>();
         if (food.contains("Effects")) {
            ListTag list = food.getListOrEmpty("Effects");
            for (int i = 0; i < list.size(); i++) {
               CompoundTag nbt = list.getCompoundOrEmpty(i);
               net.minecraft.core.Holder<MobEffect> effect = null;
               if (nbt.contains("Name")) {
                  effect = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(nbt.getStringOr("Name", ""))).orElse(null);
               }
               if (effect == null && nbt.contains("Id")) {
                  effect = switch (nbt.getIntOr("Id", 0)) {
                     case 1 -> MobEffects.SPEED;
                     case 2 -> MobEffects.SLOWNESS;
                     case 3 -> MobEffects.HASTE;
                     case 4 -> MobEffects.MINING_FATIGUE;
                     case 5 -> MobEffects.STRENGTH;
                     case 6 -> MobEffects.INSTANT_HEALTH;
                     case 7 -> MobEffects.INSTANT_DAMAGE;
                     case 8 -> MobEffects.JUMP_BOOST;
                     case 9 -> MobEffects.NAUSEA;
                     case 10 -> MobEffects.REGENERATION;
                     case 11 -> MobEffects.RESISTANCE;
                     case 12 -> MobEffects.FIRE_RESISTANCE;
                     case 13 -> MobEffects.WATER_BREATHING;
                     case 14 -> MobEffects.INVISIBILITY;
                     case 15 -> MobEffects.BLINDNESS;
                     case 16 -> MobEffects.NIGHT_VISION;
                     case 17 -> MobEffects.HUNGER;
                     case 18 -> MobEffects.WEAKNESS;
                     case 19 -> MobEffects.POISON;
                     case 20 -> MobEffects.WITHER;
                     case 21 -> MobEffects.HEALTH_BOOST;
                     case 22 -> MobEffects.ABSORPTION;
                     case 23 -> MobEffects.SATURATION;
                     case 24 -> MobEffects.GLOWING;
                     case 25 -> MobEffects.LEVITATION;
                     case 26 -> MobEffects.LUCK;
                     case 27 -> MobEffects.UNLUCK;
                     case 28 -> MobEffects.SLOW_FALLING;
                     case 29 -> MobEffects.CONDUIT_POWER;
                     case 30 -> MobEffects.DOLPHINS_GRACE;
                     case 31 -> MobEffects.BAD_OMEN;
                     case 32 -> MobEffects.HERO_OF_THE_VILLAGE;
                     case 33 -> MobEffects.DARKNESS;
                     default -> null;
                  };
               }
               if (effect != null) {
                  MobEffectInstance instance = new MobEffectInstance(effect,
                          nbt.contains("DurationTicks") ? ValueUtil.correctInt(nbt.getIntOr("DurationTicks", 0), 0, Integer.MAX_VALUE) : 100,
                          nbt.contains("Amplifier") ? ValueUtil.correctInt(nbt.getIntOr("Amplifier", 0), 0, Integer.MAX_VALUE) : 0,
                          nbt.contains("Ambient") && nbt.getBooleanOr("Ambient", false),
                          !nbt.contains("ShowParticles") || nbt.getBooleanOr("ShowParticles", false),
                          !nbt.contains("ShowIcon") || nbt.getBooleanOr("ShowIcon", false));
                  float probability = ValueUtil.correctFloat(nbt.getFloatOr("Probability", 0.0f), 0.0f, 1.0f);
                  consumeEffects.add(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(instance, probability));
               }
            }
         }
         net.minecraft.world.item.component.Consumable consumable = new net.minecraft.world.item.component.Consumable(1.6F,
               net.minecraft.world.item.ItemUseAnimation.EAT, SoundEvents.GENERIC_EAT, true, consumeEffects);
         properties.food(builder.build(), consumable);
      }
      if (registryItemLocation != null) {
         properties.setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse(registryItemLocation)));
      }
      return properties;
   }

   private static ToolMaterial getTier(CompoundTag nbtItem) {
      CompoundTag tier = nbtItem.getCompoundOrEmpty("Tier");
      int uses = tier.contains("MaxStackDamage") ? tier.getIntOr("MaxStackDamage", 0) : 250;
      int level = tier.contains("HarvestLevel") ? tier.getIntOr("HarvestLevel", 0) : 0;
      int enchantability = tier.contains("Enchantability") ? tier.getIntOr("Enchantability", 0) : 15;
      float speed = tier.contains("Efficiency") ? tier.getFloatOr("Efficiency", 0.0f) : 2.0f;
      float damage = tier.contains("EntityDamage") ? tier.getFloatOr("EntityDamage", 0.0f) : 0.0f;
      net.minecraft.tags.TagKey<Item> repairItems = ItemTags.PLANKS;
      if (tier.contains("RepairItemTag")) {
         repairItems = TagKey.create(Registries.ITEM, Identifier.parse(tier.getStringOr("RepairItemTag", "")));
      }
      net.minecraft.tags.TagKey<Block> incorrectForDrops = switch (level) {
         case 0 -> BlockTags.INCORRECT_FOR_WOODEN_TOOL;
         case 1 -> BlockTags.INCORRECT_FOR_STONE_TOOL;
         case 2 -> BlockTags.INCORRECT_FOR_IRON_TOOL;
         case 3 -> BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
         default -> BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
      };
      // 26.1 ToolMaterial 用标签表达修复材料 单件 RepairItem 暂时只能退回默认木板标签 待后续用 REPAIRABLE 组件精确还原
      return new ToolMaterial(incorrectForDrops, uses, speed, damage, enchantability, repairItems);
   }

   public static void registerDispenser() {
      if (soulstoneFull == null) { return; }
      DispenserBlock.registerBehavior(soulstoneFull, new DefaultDispenseItemBehavior() {
         public @NotNull ItemStack execute(@NotNull BlockSource source, @NotNull ItemStack item) {
            Direction enumFacing = source.state().getValue(DispenserBlock.FACING);
            double x = source.pos().getX() + (double) enumFacing.getStepX();
            double z = source.pos().getZ() + (double) enumFacing.getStepZ();
            ItemSoulstoneFilled.Spawn(null, item, source.level(), new BlockPos((int)x, source.pos().getY(), (int)z));
            item.split(1);
            return item;
         }
      });
   }

   private static Item createItem(Block block) { return new ItemNpcBlock(block, new Properties()); }

   private static void registryItem(String location, Item item, List<String> names, boolean defFiles, RegisterEvent event) {
      if (names.contains(location) || Item.getId(item) > 0 || !(item instanceof ICustomElement element)) {
         LogWriter.error("Attempt to load a registered item \"" + location + "\"");
         return;
      }
      boolean isExample = location.endsWith(":custom_itemexample") || location.endsWith(":custom_weaponexample") ||
              location.endsWith(":custom_armorexample") || location.endsWith(":custom_armorobjexample") ||
              location.endsWith(":custom_shieldexample") || location.endsWith(":custom_bowexample") || location.endsWith(":custom_toolexample") ||
              location.endsWith(":custom_axeexample") || location.endsWith(":custom_foodexample") || location.endsWith(":custom_fishingrodexample");
      if (isExample || defFiles) { CustomNpcs.proxy.createAllFiles((ICustomElement) item); }
      LogWriter.info("Load Custom Item \"" + location + "\"");
      customitems.add(element);
      names.add(location);
      registrate(event, location, item);
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void registrate(RegisterEvent event, Object name, Object value) {
      Identifier id = name instanceof Identifier ? (Identifier) name : Identifier.parse(String.valueOf(name));
      net.minecraft.core.Registry.register((net.minecraft.core.Registry) event.getRegistry(), id, value);
   }
}
