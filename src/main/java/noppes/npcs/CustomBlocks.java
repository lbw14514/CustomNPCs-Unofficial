package noppes.npcs;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.core.Direction;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlag;
import net.minecraft.world.flag.FeatureFlagRegistry;
import net.minecraft.world.item.*;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.BlockEntitySupplier;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.blocks.BlockBorder;
import noppes.npcs.blocks.BlockBuilder;
import noppes.npcs.blocks.BlockCarpentryBench;
import noppes.npcs.blocks.BlockCopy;
import noppes.npcs.blocks.BlockMailbox;
import noppes.npcs.blocks.BlockNpcRedstone;
import noppes.npcs.blocks.BlockScripted;
import noppes.npcs.blocks.BlockScriptedDoor;
import noppes.npcs.blocks.BlockWaypoint;
import noppes.npcs.blocks.custom.*;
import noppes.npcs.blocks.tiles.TileBlockAnvil;
import noppes.npcs.blocks.tiles.TileBorder;
import noppes.npcs.blocks.tiles.TileBuilder;
import noppes.npcs.blocks.tiles.TileCopy;
import noppes.npcs.blocks.tiles.TileMailbox;
import noppes.npcs.blocks.tiles.TileRedstoneBlock;
import noppes.npcs.blocks.tiles.TileScripted;
import noppes.npcs.blocks.tiles.TileScriptedDoor;
import noppes.npcs.blocks.tiles.TileWaypoint;
import noppes.npcs.blocks.custom.tiles.CustomTileEntityChest;
import noppes.npcs.blocks.custom.tiles.CustomTileEntityPortal;
import noppes.npcs.fluids.CustomFluid;
import noppes.npcs.fluids.CustomFluidType;
import noppes.npcs.items.ItemNpcBlock;
import noppes.npcs.items.custom.CustomBottleItem;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.ModData;
import noppes.npcs.util.NBTJsonUtil;
import noppes.npcs.util.Util;
import noppes.npcs.util.ValueUtil;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.io.File;
import java.lang.reflect.Constructor;
import java.util.*;
import java.util.List;

@EventBusSubscriber(modid = CustomNpcs.MODID)
public class CustomBlocks {

   public static Block redstone;
   public static Item redstone_item;
   public static Block mailbox;
   public static Item mailbox_item;
   public static Block mailbox2;
   public static Item mailbox2_item;
   public static Block mailbox3;
   public static Item mailbox3_item;
   public static Block waypoint;
   public static Item waypoint_item;
   public static Block border;
   public static Item border_item;
   public static Block scripted;
   public static Item scripted_item;
   public static Block scripted_door;
   public static Item scripted_door_item;
   public static Block builder;
   public static Item builder_item;
   public static Block copy;
   public static Item copy_item;
   public static Block carpenty;
   public static Item carpenty_item;

   public static BlockEntityType<TileBlockAnvil> tile_anvil;
   public static BlockEntityType<TileBorder> tile_border;
   public static BlockEntityType<TileBuilder> tile_builder;
   public static BlockEntityType<TileCopy> tile_copy;
   public static BlockEntityType<TileMailbox> tile_mailbox;
   public static BlockEntityType<TileRedstoneBlock> tile_redstoneblock;
   public static BlockEntityType<TileScripted> tile_scripted;
   public static BlockEntityType<TileScriptedDoor> tile_scripteddoor;
   public static BlockEntityType<TileWaypoint> tile_waypoint;
   // custom
   public static BlockEntityType<CustomTileEntityPortal> tile_custom_portal;
   public static BlockEntityType<CustomTileEntityChest> tile_custom_chest;
   public static final Map<ICustomElement, Item> customblocks = new LinkedHashMap<>();
   public static final Map<String, ICustomElement> customfluid = new TreeMap<>();
   public static CompoundTag registryNbt;

   /** Subsequence:
    * 0: minecraft:sound_event
    * 1: minecraft:fluid
    * 2: minecraft:block
    * 3: minecraft:attribute
    * 4: minecraft:mob_effect
    * 5: minecraft:particle_type
    * 6: minecraft:item
    * 7: minecraft:entity_type
    * 8: minecraft:sensor_type
    * 9: minecraft:memory_module_type
    * 10: minecraft:potion
    * 11: minecraft:enchantment
    * 12: minecraft:block_entity_type
    * 13: minecraft:painting_variant
    * 14: minecraft:stat_type
    * 15: minecraft:chunk_status
    * 16: minecraft:menu
    * 17: minecraft:recipe_type
    * 18: minecraft:recipe_serializer
    * 19: minecraft:command_argument_type
    * 20: minecraft:villager_profession
    * 21: minecraft:point_of_interest_type
    * 22: minecraft:schedule
    * 23: minecraft:activity
    * 24: minecraft:worldgen/carver
    * 25: minecraft:worldgen/feature
    * 26: minecraft:worldgen/block_state_provider_type
    * 27: minecraft:worldgen/foliage_placer_type
    * 28: minecraft:worldgen/tree_decorator_type
    * 29: forge:biome_modifier_serializers
    * 30: forge:display_contexts
    * 31: forge:entity_data_serializers
    * 32: forge:fluid_type
    * 33: forge:global_loot_modifier_serializers
    * 34: forge:holder_set_type
    * 35: forge:structure_modifier_serializers
    * 36: minecraft:worldgen/biome
    */
   @SuppressWarnings("unchecked")
   @SubscribeEvent
   public static void registerBlocks(RegisterEvent event) {
      CustomNpcs.debugData.start("Mod");
      if (event.getRegistryKey() == net.minecraft.core.registries.Registries.FLUID) {
         File blocksFile = new File(CustomNpcs.Dir, "custom_blocks.js");
         CompoundTag nbtBlocks = getBlocksNbt(blocksFile);
         boolean resave = nbtBlocks.getBooleanOr("resave", false);
         nbtBlocks.remove("resave");

         for (int i = 0; i < nbtBlocks.getListOrEmpty("Blocks").size(); i++) {
            CompoundTag nbtBlock = nbtBlocks.getListOrEmpty("Blocks").getCompoundOrEmpty(i);
            if (!nbtBlock.contains("RegistryName") || !nbtBlock.contains("BlockType")
                    || nbtBlock.getStringOr("RegistryName", "").isEmpty() || nbtBlock.getByteOr("BlockType", (byte) 0) < (byte) 0
                    || nbtBlock.getByteOr("BlockType", (byte) 0) > (byte) 6) {
               LogWriter.error("Attempt to load block pos: " + i + "; name: \"" + nbtBlock.getStringOr("RegistryName", "") + "\" - failed");
               continue;
            }
            if (nbtBlock.getByteOr("BlockType", (byte) 0) == (byte) 1) {
               String preName = "custom_fluid_" + nbtBlock.getStringOr("RegistryName", "");
               String name = NoppesUtilServer.validPath(preName);
               if (!preName.equals(name)) {
                  nbtBlock.putString("RegistryName", name);
                  resave = true;
               }
               if (!nbtBlock.contains("Properties")) {
                  nbtBlock.put("Properties", new CompoundTag());
                  resave = true;
               }
               if (nbtBlock.contains("IsOBJModel")) {
                  nbtBlock.remove("IsOBJModel");
                  resave = true;
               }
               CompoundTag propertyNbt = nbtBlock.getCompoundOrEmpty("Properties");
               if (!propertyNbt.contains("liquid") || !propertyNbt.getBooleanOr("liquid", false)) {
                  propertyNbt.putBoolean("liquid", true);
                  resave = true;
               }
               if (!propertyNbt.contains("replaceable") || !propertyNbt.getBooleanOr("replaceable", false)) {
                  propertyNbt.putBoolean("replaceable", true);
                  resave = true;
               }
               if (!propertyNbt.contains("noCollission") || !propertyNbt.getBooleanOr("noCollission", false)) {
                  propertyNbt.putBoolean("noCollission", true);
                  resave = true;
               }
               if (!propertyNbt.contains("noLootTable") || !propertyNbt.getBooleanOr("noLootTable", false)) {
                  propertyNbt.putBoolean("noLootTable", true);
                  resave = true;
               }
               if (!propertyNbt.contains("sound")) {
                  propertyNbt.putString("sound", "empty");
                  resave = true;
               }
               if (!propertyNbt.contains("pushReaction")) {
                  propertyNbt.putString("pushReaction", "DESTROY");
                  resave = true;
               }
               Identifier location = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, name);
               CustomFluidType fluidType = CustomFluidTypes.getFluidType(location);
               if (fluidType != null) { // register fluid
                  registryNbt = nbtBlock;
                  CompoundTag nbtType = nbtBlock.getCompoundOrEmpty("FluidType");
                  CompoundTag nbtProperties = nbtBlock.getCompoundOrEmpty("Properties");
                  int tickRate = nbtType.contains("tickRate") ? nbtType.getIntOr("tickRate", 0) : 5;
                  int slopeFindDistance = nbtType.contains("slopeFindDistance") ? nbtType.getIntOr("slopeFindDistance", 0) : 4;
                  int levelDecreasePerBlock = nbtType.contains("levelDecreasePerBlock") ? nbtType.getIntOr("levelDecreasePerBlock", 0) : 1;
                  float explosionResistance = Math.max(0.0F, nbtProperties.contains("explosionResistance") ? nbtProperties.getFloatOr("explosionResistance", 0.0f) : 1.0f);
                  CustomFluid source = new CustomFluid.Source(location, nbtBlock, fluidType,
                          slopeFindDistance, levelDecreasePerBlock, explosionResistance, tickRate);
                  CustomFluid flowing = new CustomFluid.Flowing(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "flowing_" + location.getPath()), nbtBlock,
                          fluidType, slopeFindDistance, levelDecreasePerBlock, explosionResistance, tickRate);
                  source.setLinks(source, flowing, null, null, null);
                  flowing.setLinks(source, flowing, null, null, null);
                  BucketItem bucket = new BucketItem(source, (new Item.Properties()).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath(location.getNamespace(), location.getPath().replace("fluid_", "") + "_bucket"))).craftRemainder(Items.BUCKET).stacksTo(1));
                  CustomBottleItem bottle = new CustomBottleItem(source, (new Item.Properties()).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath(location.getNamespace(), location.getPath().replace("fluid_", "") + "_bottle"))).craftRemainder(Items.GLASS_BOTTLE).stacksTo(LayeredCauldronBlock.MAX_FILL_LEVEL));
                  CustomBlockLiquid block = new CustomBlockLiquid(location, () -> source, getProperty(nbtBlock).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, location)), nbtBlock);
                  flowing.setLinks(source, flowing, block, bucket, bottle);
                  source.setLinks(source, flowing, block, bucket, bottle);
                  registrate(event, flowing.getLocation(), flowing);
                  registrate(event, source.getLocation(), source);
                  LogWriter.debug("Load Custom Fluid: \"" + location + "\"");
                  customfluid.put(location.toString(), source);
               }
            } // Liquid
         }
         registryNbt = null;
         if (resave) { Util.instance.saveFile(blocksFile, nbtBlocks); }
      } // 1
      if (event.getRegistryKey() == net.minecraft.core.registries.Registries.BLOCK) {
         registrate(event, CustomNpcs.MODID + ":npcredstoneblock", redstone = new BlockNpcRedstone());
         registrate(event, CustomNpcs.MODID + ":npcmailbox", mailbox = new BlockMailbox(0));
         registrate(event, CustomNpcs.MODID + ":npcmailbox2", mailbox2 = new BlockMailbox(1));
         registrate(event, CustomNpcs.MODID + ":npcmailbox3", mailbox3 = new BlockMailbox(2));
         registrate(event, CustomNpcs.MODID + ":npcwaypoint", waypoint = new BlockWaypoint());
         registrate(event, CustomNpcs.MODID + ":npcborder", border = new BlockBorder());
         registrate(event, CustomNpcs.MODID + ":npcscripted", scripted = new BlockScripted());
         registrate(event, CustomNpcs.MODID + ":npcscripteddoor", scripted_door = new BlockScriptedDoor());
         registrate(event, CustomNpcs.MODID + ":npcbuilderblock", builder = new BlockBuilder());
         registrate(event, CustomNpcs.MODID + ":npccopyblock", copy = new BlockCopy());
         registrate(event, CustomNpcs.MODID + ":npccarpentybench", carpenty = new BlockCarpentryBench());

         // Custom Blocks
         List<String> names = new ArrayList<>();
         names.add(CustomNpcs.MODID + ":npcredstoneblock");
         names.add(CustomNpcs.MODID + ":npcmailbox");
         names.add(CustomNpcs.MODID + ":npcmailbox2");
         names.add(CustomNpcs.MODID + ":npcmailbox3");
         names.add(CustomNpcs.MODID + ":npcwaypoint");
         names.add(CustomNpcs.MODID + ":npcborder");
         names.add(CustomNpcs.MODID + ":npcscripted");
         names.add(CustomNpcs.MODID + ":npcscripteddoor");
         names.add(CustomNpcs.MODID + ":npcbuilderblock");
         names.add(CustomNpcs.MODID + ":npccopyblock");
         names.add(CustomNpcs.MODID + ":npccarpentybench");
         File blocksFile = new File(CustomNpcs.Dir, "custom_blocks.js");
         CompoundTag nbtBlocks = getBlocksNbt(blocksFile);
         boolean resave = nbtBlocks.getBooleanOr("resave", false);
         nbtBlocks.remove("resave");

         for (int i = 0; i < nbtBlocks.getListOrEmpty("Blocks").size(); i++) {
            CompoundTag nbtBlock = nbtBlocks.getListOrEmpty("Blocks").getCompoundOrEmpty(i);
            if (!nbtBlock.contains("RegistryName") || !nbtBlock.contains("BlockType")
                    || nbtBlock.getStringOr("RegistryName", "").isEmpty() || nbtBlock.getByteOr("BlockType", (byte) 0) < (byte) 0
                    || nbtBlock.getByteOr("BlockType", (byte) 0) > (byte) 6) {
               LogWriter.error("Attempt to load block pos: " + i + "; name: \"" + nbtBlock.getStringOr("RegistryName", "") + "\" - failed");
               continue;
            }
            String preName = nbtBlock.getStringOr("RegistryName", "");
            String name = NoppesUtilServer.validPath(preName);
            if (!preName.equals(name)) {
               nbtBlock.putString("RegistryName", name);
               resave = true;
            }
            String location = CustomNpcs.MODID + ":custom_" + name;
            if (!nbtBlock.contains("Properties")) {
               nbtBlock.put("Properties", new CompoundTag());
               resave = true;
            }
            if (nbtBlock.getByteOr("BlockType", (byte) 0) != (byte) 1 &&
                    nbtBlock.getCompoundOrEmpty("Properties").contains("liquid") &&
                    nbtBlock.getCompoundOrEmpty("Properties").getBooleanOr("liquid", false)) {
               nbtBlock.getCompoundOrEmpty("Properties").putBoolean("liquid", false);
               resave = true;
            }
            registryNbt = nbtBlock;
            BlockBehaviour.Properties prop = getProperty(nbtBlock).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, Identifier.parse(location)));
            switch (nbtBlock.getByteOr("BlockType", (byte) 0)) {
               case (byte) 1: {
                  if (name.equals("liquidexample") && !nbtBlock.contains("-Description")) {
                     nbtBlock.putString("-Description", ModData.getExampleLiquid().getStringOr("-Description", ""));
                     resave = true;
                  }
                  ICustomElement element = customfluid.get(CustomNpcs.MODID + ":custom_fluid_" + name);
                  if (element instanceof CustomFluid fluid && fluid.getBlock() != null) {
                     registryBlock(location, fluid.getBlock(), names, nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);
                     registryBlock(location + "_cauldron",
                             new CustomCauldronBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WATER_CAULDRON).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, Identifier.parse(location + "_cauldron"))),
                                     new CauldronInteraction.Dispatcher(), fluid, nbtBlock),
                             names, nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);

                  }
                  break;
               } // Liquid
               case (byte) 2: {
                  if (nbtBlock.contains("SoundOpen")) {
                     String n = nbtBlock.getStringOr("SoundOpen", "");
                     String v = NoppesUtilServer.validPath(n);
                     if (!n.equals(v)) {
                        nbtBlock.putString("SoundOpen", v);
                        resave = true;
                     }
                  }
                  if (nbtBlock.contains("SoundClose")) {
                     String n = nbtBlock.getStringOr("SoundClose", "");
                     String v = NoppesUtilServer.validPath(n);
                     if (!n.equals(v)) {
                        nbtBlock.putString("SoundClose", v);
                        resave = true;
                     }
                  }
                  if (nbtBlock.contains("-Description")) {
                     if (name.equals("chestexample")) {
                        nbtBlock.putString("-Description", ModData.getExampleChest().getStringOr("-Description", ""));
                        nbtBlock.putBoolean("IsChest", true);
                     }
                     else {
                        nbtBlock.putString("-Description", ModData.getExampleContainer().getStringOr("-Description", ""));
                        nbtBlock.remove("IsChest");
                     }
                     resave = true;
                  }
                  registryBlock(location, new CustomChest(prop, nbtBlock), names, nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Chest
               case (byte) 3: {
                  if (name.equals("stairsexample") && !nbtBlock.contains("-Description")) {
                     nbtBlock.putString("-Description", ModData.getExampleStairs().getStringOr("-Description", ""));
                     resave = true;
                  }
                  Block planks = null;
                  if (nbtBlock.contains("Planks")) {
                     planks = BuiltInRegistries.BLOCK.getValue(Identifier.parse(nbtBlock.getStringOr("Planks", "")));
                  }
                  if (planks == null) { planks = Blocks.OAK_PLANKS; }
                  registryBlock(location, new CustomBlockStairs(planks.defaultBlockState(), prop, nbtBlock), names,
                          nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Stairs
               case (byte) 4: {
                  if (name.equals("slabexample") && !nbtBlock.contains("-Description")) {
                     nbtBlock.putString("-Description", ModData.getExampleSlab().getStringOr("-Description", ""));
                     resave = true;
                  }
                  registryBlock(location, new CustomBlockSlab(prop, nbtBlock), names,
                          nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Slab
               case (byte) 5: {
                  if (nbtBlock.contains("DimensionID")) {
                     String n = nbtBlock.getStringOr("DimensionID", "");
                     String v = NoppesUtilServer.validPath(n);
                     if (!n.equals(v)) {
                        nbtBlock.putString("DimensionID", v);
                        resave = true;
                     }
                  }
                  if (nbtBlock.contains("HomeDimensionID")) {
                     String n = nbtBlock.getStringOr("HomeDimensionID", "");
                     String v = NoppesUtilServer.validPath(n);
                     if (!n.equals(v)) {
                        nbtBlock.putString("HomeDimensionID", v);
                        resave = true;
                     }
                  }
                  if (nbtBlock.contains("RenderData") && nbtBlock.getCompoundOrEmpty("RenderData").contains("SpawnParticle")) {
                     String n = nbtBlock.getCompoundOrEmpty("RenderData").getStringOr("SpawnParticle", "");
                     String v = NoppesUtilServer.validPath(n);
                     if (!n.equals(v)) {
                        nbtBlock.getCompoundOrEmpty("RenderData").putString("SpawnParticle", v);
                        resave = true;
                     }
                  }
                  if (name.equals("portalexample") && !nbtBlock.contains("-Description")) {
                     nbtBlock.putString("-Description", ModData.getExamplePortal().getStringOr("-Description", ""));
                     resave = true;
                  }
                  registryBlock(location, new CustomBlockPortal(prop, nbtBlock), names,
                          nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Portal
               case (byte) 6: {
                  if (name.equals("doorexample") && !nbtBlock.contains("-Description")) {
                     nbtBlock.putString("-Description", ModData.getExampleDoor().getStringOr("-Description", ""));
                     resave = true;
                  }
                  registryBlock(location, new CustomDoor(prop, getSetType(nbtBlock), nbtBlock), names,
                          nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Door
               default: {
                  if (name.equals("blockexample") && nbtBlock.contains("-Description")) {
                     nbtBlock.putString("-Description", ModData.getExampleBlock().getStringOr("-Description", ""));
                     resave = true;
                  }
                  registryBlock(location, new CustomBlock(prop, nbtBlock), names,
                          nbtBlock.getBooleanOr("CreateDefaultFiles", false), event);
                  break;
               } // Simple
            }
            if (nbtBlock.getBooleanOr("CreateDefaultFiles", false)) {
               nbtBlock.remove("CreateDefaultFiles");
               resave = true;
            }
         }
         if (resave) { Util.instance.saveFile(blocksFile, nbtBlocks); }
         registryNbt = null;
         // Sorting:
         List<Map.Entry<ICustomElement, Item>> entries = new ArrayList<>(customblocks.entrySet());
         entries.sort(Comparator.comparing((Map.Entry<ICustomElement, Item> entry) -> entry.getKey().getElementType())
                 .thenComparing((entry) -> entry.getKey().getCustomName()));
         customblocks.clear();
         for (Map.Entry<ICustomElement, Item> entry : entries) { customblocks.put(entry.getKey(), entry.getValue()); }
      } // 2
      if (event.getRegistryKey() == net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE) {
         registrate(event, CustomNpcs.MODID + ":tileblockanvil", tile_anvil = (BlockEntityType<TileBlockAnvil>) createTile(TileBlockAnvil::new, carpenty));
         registrate(event, CustomNpcs.MODID + ":tilenpcborder", tile_border = (BlockEntityType<TileBorder>) createTile(TileBorder::new, border));
         registrate(event, CustomNpcs.MODID + ":tilenpcbuilder", tile_builder = (BlockEntityType<TileBuilder>) createTile(TileBuilder::new, builder));
         registrate(event, CustomNpcs.MODID + ":tilenpccopy", tile_copy = (BlockEntityType<TileCopy>) createTile(TileCopy::new, copy));
         registrate(event, CustomNpcs.MODID + ":tilemailbox", tile_mailbox = (BlockEntityType<TileMailbox>) createTile(TileMailbox::new, mailbox, mailbox2, mailbox3));
         registrate(event, CustomNpcs.MODID + ":tileredstoneblock", tile_redstoneblock = (BlockEntityType<TileRedstoneBlock>) createTile(TileRedstoneBlock::new, redstone));
         registrate(event, CustomNpcs.MODID + ":tilenpcscripted", tile_scripted = (BlockEntityType<TileScripted>) createTile(TileScripted::new, scripted));
         registrate(event, CustomNpcs.MODID + ":tilenpcscripteddoor", tile_scripteddoor = (BlockEntityType<TileScriptedDoor>) createTile(TileScriptedDoor::new, scripted_door));
         registrate(event, CustomNpcs.MODID + ":tilewaypoint", tile_waypoint = (BlockEntityType<TileWaypoint>) createTile(TileWaypoint::new, waypoint));
         // custom
         List<CustomBlockPortal> portals = new ArrayList<>();
         List<CustomChest> chests = new ArrayList<>();
         for (ICustomElement element : customblocks.keySet()) {
            if (element instanceof CustomBlockPortal portal) { portals.add(portal); }
            else if (element instanceof CustomChest chest) { chests.add(chest); }
         }
         if (!portals.isEmpty()) {
            registrate(event, CustomNpcs.MODID + ":tilecustomportal",
                    tile_custom_portal = (BlockEntityType<CustomTileEntityPortal>) createTile(CustomTileEntityPortal::new, portals.toArray(new Block[0])));
         }
         if (!chests.isEmpty()) {
            registrate(event, CustomNpcs.MODID + ":tilecustomchest",
                    tile_custom_chest = (BlockEntityType<CustomTileEntityChest>) createTile(CustomTileEntityChest::new, chests.toArray(new Block[0])));
         }
      } // 12
      CustomNpcs.debugData.end("Mod");
   }

   public static CompoundTag getBlocksNbt(File file) {
      CompoundTag compound = ModData.getExampleBlocks().copy();
      ListTag listBlocks = compound.getListOrEmpty("Blocks");

      CompoundTag nbtInFile = new CompoundTag();
      boolean resave = false;
      try { if (file.exists()) { nbtInFile = NBTJsonUtil.LoadFile(file); } }
      catch (Exception e) { LogWriter.error("Try Load " + file.getName() + ": ", e); }

      List<String> names = new ArrayList<>();
      ListTag listInFile = nbtInFile.getListOrEmpty("Blocks");
      ListTag exampleBlocks = listBlocks.copy();
      for (int i = 0; i < listInFile.size(); i++) {
         CompoundTag nbtBlock = listInFile.getCompoundOrEmpty(i);
         String name = nbtBlock.getStringOr("RegistryName", "");
         boolean isExample = false;
         for (int j = 0; j < exampleBlocks.size(); j++) {
            if (name.equals(exampleBlocks.getCompoundOrEmpty(j).getStringOr("RegistryName", ""))) {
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
            nbtBlock.putString("RegistryName", name);
            resave = true;
         }
         names.add(name);
         if (!isExample) { listBlocks.add(nbtBlock); }
      }
      compound.putBoolean("resave", resave);
      return compound;
   }

   private static void registryBlock(String location, Block block, List<String> names, boolean defFiles, RegisterEvent event) {
      if (names.contains(location) || Block.getId(block.defaultBlockState()) > 0 || !(block instanceof ICustomElement element)) {
         LogWriter.error("Attempt to load a registered block \"" + location + "\"");
         return;
      }
      boolean isExample = location.endsWith(":custom_blockexample") || location.endsWith(":custom_liquidexample") ||
              location.endsWith(":custom_facingblockexample") || location.endsWith(":custom_stairsexample") ||
              location.endsWith(":custom_slabexample") || location.endsWith(":custom_portalexample") || location.endsWith(":custom_chestexample")
              || location.endsWith(":custom_containerexample") || location.endsWith(":custom_doorexample");
      if (isExample || defFiles) { CustomNpcs.proxy.createAllFiles((ICustomElement) block); }
      LogWriter.info("Load Custom Block \"" + location + "\"");
      if (!(block instanceof CustomBlockLiquid)) {
         if (block instanceof CustomDoor door) { customblocks.put(element, new DoubleHighBlockItem(door, new Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse(location))))); }
         else { customblocks.put(element, new ItemNpcBlock(block, new Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse(location))))); }
      }
      names.add(location);
      registrate(event, location, block);
   }

   @SuppressWarnings("deprecation")
   public static BlockBehaviour.Properties getProperty(CompoundTag nbtBlock) {
      BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
      CompoundTag nbtProperties = nbtBlock.getCompoundOrEmpty("Properties");

      if (nbtProperties.contains("noCollission") && nbtProperties.getBooleanOr("noCollission", false)) { properties.noCollision(); }
      if (nbtProperties.contains("noOcclusion") && nbtProperties.getBooleanOr("noOcclusion", false)) { properties.noOcclusion(); }
      if (nbtProperties.contains("randomTicks") && nbtProperties.getBooleanOr("randomTicks", false)) { properties.randomTicks(); }
      if (nbtProperties.contains("dynamicShape") && nbtProperties.getBooleanOr("dynamicShape", false)) { properties.dynamicShape(); }
      if (nbtProperties.contains("ignitedByLava") && nbtProperties.getBooleanOr("ignitedByLava", false)) { properties.ignitedByLava(); }
      if (nbtProperties.contains("liquid") && nbtProperties.getBooleanOr("liquid", false)) { properties.liquid(); }
      if (nbtProperties.contains("forceSolidOn") && nbtProperties.getBooleanOr("forceSolidOn", false)) { properties.forceSolidOn(); }
      if (nbtProperties.contains("forceSolidOff") && nbtProperties.getBooleanOr("forceSolidOff", false)) { properties.forceSolidOff(); }
      if (nbtProperties.contains("isAir") && nbtProperties.getBooleanOr("isAir", false)) { properties.air(); }
        // 26.1 Properties.noParticlesOnBreak 已移除 CustomBlock.spawnDestroyParticles 读取 nbtData.Properties.noParticlesOnBreak 决定是否生成破坏粒子
      if (nbtProperties.contains("replaceable") && nbtProperties.getBooleanOr("replaceable", false)) { properties.replaceable(); }
      if (nbtProperties.contains("noLootTable") && nbtProperties.getBooleanOr("noLootTable", false)) { properties.noLootTable(); }
      if (nbtProperties.contains("requiresCorrectToolForDrops") && nbtProperties.getBooleanOr("requiresCorrectToolForDrops", false)) { properties.requiresCorrectToolForDrops(); }

      if (nbtProperties.contains("lightLevel")) { properties.lightLevel((state) -> nbtProperties.getIntOr("lightLevel", 0)); }

      if (nbtProperties.contains("friction")) { properties.friction(ValueUtil.correctFloat(nbtProperties.getFloatOr("friction", 0.0f), 0.0f, 1.0f)); }
      if (nbtProperties.contains("speedFactor")) { properties.speedFactor(ValueUtil.correctFloat(nbtProperties.getFloatOr("speedFactor", 0.0f), 0.05f, 10.0f)); }
      if (nbtProperties.contains("jumpFactor")) { properties.jumpFactor(ValueUtil.correctFloat(nbtProperties.getFloatOr("jumpFactor", 0.0f), 0.05f, 10.0f)); }
      if (nbtProperties.contains("destroyTime")) { properties.destroyTime(nbtProperties.getFloatOr("destroyTime", 0.0f)); }
      if (nbtProperties.contains("explosionResistance")) { properties.explosionResistance(nbtProperties.getFloatOr("explosionResistance", 0.0f)); }

      if (nbtProperties.contains("mapColor")) { properties.mapColor(getMapColor(nbtProperties.getStringOr("mapColor", "").toLowerCase())); }
      if (nbtProperties.contains("mapColor")) {
         try {
            Constructor<MapColor> constructor = MapColor.class.getDeclaredConstructor(int.class, int.class);
            constructor.trySetAccessible();
            properties.mapColor(constructor.newInstance(62, nbtProperties.getIntOr("mapColor", 0)));
         }
         catch (Exception e) { LogWriter.error(e); }
      }

      if (nbtProperties.contains("sound")) { properties.sound(getSound(nbtProperties.getStringOr("sound", "").toLowerCase())); }
      if (nbtProperties.contains("sound")) {
         CompoundTag nbt = nbtProperties.getCompoundOrEmpty("sound");
         SoundEvent breakSound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbt.getStringOr("breakSound", "")));
         if (breakSound == null) { breakSound = SoundEvents.EMPTY; }
         SoundEvent stepSound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbt.getStringOr("stepSound", "")));
         if (stepSound == null) { stepSound = SoundEvents.EMPTY; }
         SoundEvent placeSound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbt.getStringOr("placeSound", "")));
         if (placeSound == null) { placeSound = SoundEvents.EMPTY; }
         SoundEvent hitSound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbt.getStringOr("hitSound", "")));
         if (hitSound == null) { hitSound = SoundEvents.EMPTY; }
         SoundEvent fallSound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbt.getStringOr("fallSound", "")));
         if (fallSound == null) { fallSound = SoundEvents.EMPTY; }
         properties.sound(new SoundType(nbt.contains("volume") ? ValueUtil.correctFloat(nbt.getFloatOr("volume", 0.0f), 0.05f, 5.0f) : 1.0f,
                 nbt.contains("pitch") ? ValueUtil.correctFloat(nbt.getFloatOr("volume", 0.0f), 0.05f, 5.0f) : 1.0f,
                 breakSound,
                 stepSound,
                 placeSound,
                 hitSound,
                 fallSound));
      }
      if (nbtProperties.contains("pushReaction")) { properties.pushReaction(getPushReaction(nbtProperties.getStringOr("pushReaction", "").toLowerCase())); }

      if (nbtProperties.contains("isValidSpawn")) {
         switch (nbtProperties.getStringOr("isValidSpawn", "").toLowerCase()) {
            case "always" -> properties.isValidSpawn((state, level, pos, entityType) -> true);
            case "never" -> properties.isValidSpawn((state, level, pos, entityType) -> false);
            case "ocelotorparrot" -> properties.isValidSpawn((state, level, pos, entityType) -> entityType == EntityType.OCELOT || entityType == EntityType.PARROT);
            case "polarbear" -> properties.isValidSpawn((state, level, pos, entityType) -> entityType == EntityType.POLAR_BEAR);
            case "fireimmune" -> properties.isValidSpawn((state, level, pos, entityType) -> entityType.fireImmune());
            default -> properties.isValidSpawn((state, level, pos, entityType) -> {
               String name = NoppesUtilServer.validPath(nbtProperties.getStringOr("isValidSpawn", ""));
               EntityType<?> eType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(name));
               return eType != null ? entityType == eType : state.isFaceSturdy(level, pos, Direction.UP) && state.getLightEmission(level, pos) < 14;
            });
         }
      }
      if (nbtProperties.contains("isRedstoneConductor")) {
         switch (nbtProperties.getStringOr("isRedstoneConductor", "").toLowerCase()) {
            case "always" -> properties.isRedstoneConductor((state, level, pos) -> true);
            case "never" -> properties.isRedstoneConductor((state, level, pos) -> false);
         }
      }
      if (nbtProperties.contains("isSuffocating")) {
         switch (nbtProperties.getStringOr("isSuffocating", "").toLowerCase()) {
            case "never" -> properties.isSuffocating((state, level, pos) -> false);
            case "pistonbase" -> properties.isSuffocating((state, level, pos) -> !state.getValue(PistonBaseBlock.EXTENDED));
            case "shulkerbox" -> properties.isSuffocating((state, level, pos) -> {
               if (level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity tile) {
                  return tile.isClosed();
               }
               return true;
            });
         }
      }
      if (nbtProperties.contains("isViewBlocking")) {
         switch (nbtProperties.getStringOr("isViewBlocking", "").toLowerCase()) {
            case "always" -> properties.isViewBlocking((state, level, pos) -> true);
            case "never" -> properties.isViewBlocking((state, level, pos) -> false);
            case "snowlayers" -> properties.isViewBlocking((state, level, pos) -> state.getValue(SnowLayerBlock.LAYERS) >= 8);
            case "pistonbase" -> properties.isViewBlocking((state, level, pos) -> !state.getValue(PistonBaseBlock.EXTENDED));
            case "shulkerbox" -> properties.isViewBlocking((state, level, pos) -> {
               if (level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity tile) {
                  return tile.isClosed();
               }
               return true;
            });
         }
      }
      if (nbtProperties.contains("hasPostProcess") && nbtProperties.getStringOr("hasPostProcess", "").equalsIgnoreCase("always")) {
            // 2026-12-19 26.1 Properties.hasPostProcess 谓词改为 postProcess 返回需要后处理的位置 原 always 返回方块自身坐标
            properties.postProcess((state, level, pos) -> pos);
        }
        if (nbtProperties.contains("emissiveRendering")) {
         switch (nbtProperties.getStringOr("emissiveRendering", "").toLowerCase()) {
            case "always" -> properties.emissiveRendering((state, level, pos) -> true);
            case "sculksensorblock" -> properties.emissiveRendering((state, level, pos) -> SculkSensorBlock.getPhase(state) == SculkSensorPhase.ACTIVE);
         }
      }
      if (nbtProperties.contains("offsetType")) {
         switch (nbtProperties.getStringOr("offsetType", "").toLowerCase()) {
            case "xz" -> properties.offsetType(BlockBehaviour.OffsetType.XZ);
            case "xyz" -> properties.offsetType(BlockBehaviour.OffsetType.XYZ);
            default ->  properties.offsetType(BlockBehaviour.OffsetType.NONE);
         }
      }
      if (nbtProperties.contains("instrument")) {
         switch (nbtProperties.getStringOr("instrument", "").toLowerCase()) {
            case "harp" -> properties.instrument(NoteBlockInstrument.HARP);
            case "basedrum" -> properties.instrument(NoteBlockInstrument.BASEDRUM);
            case "snare" -> properties.instrument(NoteBlockInstrument.SNARE);
            case "hat" -> properties.instrument(NoteBlockInstrument.HAT);
            case "bass" -> properties.instrument(NoteBlockInstrument.BASS);
            case "flute" -> properties.instrument(NoteBlockInstrument.FLUTE);
            case "bell" -> properties.instrument(NoteBlockInstrument.BELL);
            case "guitar" -> properties.instrument(NoteBlockInstrument.GUITAR);
            case "chime" -> properties.instrument(NoteBlockInstrument.CHIME);
            case "xylophone" -> properties.instrument(NoteBlockInstrument.XYLOPHONE);
            case "iron_xylophone" -> properties.instrument(NoteBlockInstrument.IRON_XYLOPHONE);
            case "cow_bell" -> properties.instrument(NoteBlockInstrument.COW_BELL);
            case "didgeridoo" -> properties.instrument(NoteBlockInstrument.DIDGERIDOO);
            case "bit" -> properties.instrument(NoteBlockInstrument.BIT);
            case "banjo" -> properties.instrument(NoteBlockInstrument.BANJO);
            case "pling" -> properties.instrument(NoteBlockInstrument.PLING);
            case "zombie" -> properties.instrument(NoteBlockInstrument.ZOMBIE);
            case "skeleton" -> properties.instrument(NoteBlockInstrument.SKELETON);
            case "creeper" -> properties.instrument(NoteBlockInstrument.CREEPER);
            case "dragon" -> properties.instrument(NoteBlockInstrument.DRAGON);
            case "wither_skeleton" -> properties.instrument(NoteBlockInstrument.WITHER_SKELETON);
            case "piglin" -> properties.instrument(NoteBlockInstrument.PIGLIN);
            case "custom_head" -> properties.instrument(NoteBlockInstrument.CUSTOM_HEAD);
         }
      }
        if (nbtProperties.contains("lootFrom")) {
            Block source = BuiltInRegistries.BLOCK.getValue(Identifier.parse(nbtProperties.getStringOr("lootFrom", "")));
            if (source != null) {
                // 2026-12-19 26.1 Properties.lootFrom 已移除 直接继承来源方块的战利品表键
                properties.overrideLootTable(source.getLootTable());
            }
        }
        if (nbtProperties.contains("lootTable")) {
         properties.overrideLootTable(Optional.of(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, Identifier.parse(nbtProperties.getStringOr("lootTable", "")))));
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

      return properties;
   }

   private static BlockSetType getSetType(CompoundTag nbtBlock) {
      CompoundTag blockSetType = nbtBlock.getCompoundOrEmpty("BlockSetType");
      if (blockSetType.contains("Name")) {
         String name = blockSetType.getStringOr("Name", "");
         Optional<BlockSetType> bst = BlockSetType.values().filter(setType -> setType.name().equals(name)).findAny();
         if (bst.isPresent()) { return bst.get(); }

         SoundType soundType = getSound(blockSetType.getStringOr("SoundType", ""));
         if (soundType == SoundType.EMPTY) { soundType = SoundType.WOOD; }
         SoundEvent doorClose = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundDoorClose", "")));
         if (doorClose == null) { doorClose = SoundEvents.WOODEN_DOOR_CLOSE; }
         SoundEvent doorOpen = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundDoorOpen", "")));
         if (doorOpen == null) { doorOpen = SoundEvents.WOODEN_DOOR_OPEN; }
         SoundEvent trapDoorClose = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundTrapDoorClose", "")));
         if (trapDoorClose == null) { trapDoorClose = SoundEvents.WOODEN_TRAPDOOR_CLOSE; }
         SoundEvent trapDoorOpen = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundTrapDoorOpen", "")));
         if (trapDoorOpen == null) { trapDoorOpen = SoundEvents.WOODEN_TRAPDOOR_OPEN; }
         SoundEvent plateClickOff = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundPlateClickOff", "")));
         if (plateClickOff == null) { plateClickOff = SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_OFF; }
         SoundEvent plateClickOn = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundPlateClickOn", "")));
         if (plateClickOn == null) { plateClickOn = SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_ON; }
         SoundEvent buttonClickOff = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundButtonClickOff", "")));
         if (buttonClickOff == null) { buttonClickOff = SoundEvents.WOODEN_BUTTON_CLICK_OFF; }
         SoundEvent buttonClickOn = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(blockSetType.getStringOr("SoundButtonClickOn", "")));
         if (buttonClickOn == null) { buttonClickOn = SoundEvents.WOODEN_BUTTON_CLICK_ON; }
         return new BlockSetType(name,
                 !blockSetType.contains("CanOpenByHand") || blockSetType.getBooleanOr("CanOpenByHand", false),
                 blockSetType.getBooleanOr("CanOpenByWindCharge", false),
                 blockSetType.getBooleanOr("CanButtonBeActivatedByArrows", false),
                 BlockSetType.PressurePlateSensitivity.EVERYTHING,
                 soundType, doorClose, doorOpen, trapDoorClose, trapDoorOpen, plateClickOff, plateClickOn, buttonClickOff, buttonClickOn);
      }
      return BlockSetType.OAK;
   }

   @SuppressWarnings("ConstantConditions")
   private static BlockEntityType<?> createTile(BlockEntitySupplier<?> factoryIn, Block... blocks) {
      return new BlockEntityType(factoryIn, blocks);
   }

   private static MapColor getMapColor(@Nonnull String name) {
      return switch (name) {
         case "grass" -> MapColor.GRASS;
         case "sand" -> MapColor.SAND;
         case "wool" -> MapColor.WOOL;
         case "fire" -> MapColor.FIRE;
         case "ice" -> MapColor.ICE;
         case "metal" -> MapColor.METAL;
         case "plant" -> MapColor.PLANT;
         case "snow" -> MapColor.SNOW;
         case "clay" -> MapColor.CLAY;
         case "dirt" -> MapColor.DIRT;
         case "stone" -> MapColor.STONE;
         case "water" -> MapColor.WATER;
         case "wood" -> MapColor.WOOD;
         case "quartz" -> MapColor.QUARTZ;
         case "color_light_blue" -> MapColor.COLOR_LIGHT_BLUE;
         case "color_light_green" -> MapColor.COLOR_LIGHT_GREEN;
         case "color_light_gray" -> MapColor.COLOR_LIGHT_GRAY;
         case "color_orange" -> MapColor.COLOR_ORANGE;
         case "color_magenta" -> MapColor.COLOR_MAGENTA;
         case "color_yellow" -> MapColor.COLOR_YELLOW;
         case "color_pink" -> MapColor.COLOR_PINK;
         case "color_gray" -> MapColor.COLOR_GRAY;
         case "color_cyan" -> MapColor.COLOR_CYAN;
         case "color_purple" -> MapColor.COLOR_PURPLE;
         case "color_blue" -> MapColor.COLOR_BLUE;
         case "color_brown" -> MapColor.COLOR_BROWN;
         case "color_green" -> MapColor.COLOR_GREEN;
         case "color_red" -> MapColor.COLOR_RED;
         case "color_black" -> MapColor.COLOR_BLACK;
         case "gold" -> MapColor.GOLD;
         case "diamond" -> MapColor.DIAMOND;
         case "lapis" -> MapColor.LAPIS;
         case "emerald" -> MapColor.EMERALD;
         case "podzol" -> MapColor.PODZOL;
         case "nether" -> MapColor.NETHER;
         case "terracotta_light_blue" -> MapColor.TERRACOTTA_LIGHT_BLUE;
         case "terracotta_light_green" -> MapColor.TERRACOTTA_LIGHT_GREEN;
         case "terracotta_light_gray" -> MapColor.TERRACOTTA_LIGHT_GRAY;
         case "terracotta_white" -> MapColor.TERRACOTTA_WHITE;
         case "terracotta_orange" -> MapColor.TERRACOTTA_ORANGE;
         case "terracotta_magenta" -> MapColor.TERRACOTTA_MAGENTA;
         case "terracotta_yellow" -> MapColor.TERRACOTTA_YELLOW;
         case "terracotta_pink" -> MapColor.TERRACOTTA_PINK;
         case "terracotta_gray" -> MapColor.TERRACOTTA_GRAY;
         case "terracotta_cyan" -> MapColor.TERRACOTTA_CYAN;
         case "terracotta_purple" -> MapColor.TERRACOTTA_PURPLE;
         case "terracotta_blue" -> MapColor.TERRACOTTA_BLUE;
         case "terracotta_brown" -> MapColor.TERRACOTTA_BROWN;
         case "terracotta_green" -> MapColor.TERRACOTTA_GREEN;
         case "terracotta_red" -> MapColor.TERRACOTTA_RED;
         case "terracotta_black" -> MapColor.TERRACOTTA_BLACK;
         case "crimson_nylium" -> MapColor.CRIMSON_NYLIUM;
         case "crimson_stem" -> MapColor.CRIMSON_STEM;
         case "crimson_hyphae" -> MapColor.CRIMSON_HYPHAE;
         case "warped_nylium" -> MapColor.WARPED_NYLIUM;
         case "warped_stem" -> MapColor.WARPED_STEM;
         case "warped_hyphae" -> MapColor.WARPED_HYPHAE;
         case "warped_wart_block" -> MapColor.WARPED_WART_BLOCK;
         case "deepslate" -> MapColor.DEEPSLATE;
         case "raw_iron" -> MapColor.RAW_IRON;
         case "glow_lichen" -> MapColor.GLOW_LICHEN;
         default -> MapColor.NONE;
      };
   }

   private static SoundType getSound(@Nonnull String name) {
      return switch (name) {
         case "wood" -> SoundType.WOOD;
         case "gravel" -> SoundType.GRAVEL;
         case "grass" -> SoundType.GRASS;
         case "lily_pad" -> SoundType.LILY_PAD;
         case "stone" -> SoundType.STONE;
         case "metal" -> SoundType.METAL;
         case "glass" -> SoundType.GLASS;
         case "wool" -> SoundType.WOOL;
         case "sand" -> SoundType.SAND;
         case "snow" -> SoundType.SNOW;
         case "powder_snow" -> SoundType.POWDER_SNOW;
         case "ladder" -> SoundType.LADDER;
         case "anvil" -> SoundType.ANVIL;
         case "slime_block" -> SoundType.SLIME_BLOCK;
         case "honey_block" -> SoundType.HONEY_BLOCK;
         case "wet_grass" -> SoundType.WET_GRASS;
         case "coral_block" -> SoundType.CORAL_BLOCK;
         case "bamboo" -> SoundType.BAMBOO;
         case "bamboo_sapling" -> SoundType.BAMBOO_SAPLING;
         case "scaffolding" -> SoundType.SCAFFOLDING;
         case "sweet_berry_bush" -> SoundType.SWEET_BERRY_BUSH;
         case "crop" -> SoundType.CROP;
         case "hard_crop" -> SoundType.HARD_CROP;
         case "vine" -> SoundType.VINE;
         case "nether_wart" -> SoundType.NETHER_WART;
         case "lantern" -> SoundType.LANTERN;
         case "stem" -> SoundType.STEM;
         case "nylium" -> SoundType.NYLIUM;
         case "fungus" -> SoundType.FUNGUS;
         case "roots" -> SoundType.ROOTS;
         case "shroomlight" -> SoundType.SHROOMLIGHT;
         case "weeping_vines" -> SoundType.WEEPING_VINES;
         case "twisting_vines" -> SoundType.TWISTING_VINES;
         case "soul_sand" -> SoundType.SOUL_SAND;
         case "soul_soil" -> SoundType.SOUL_SOIL;
         case "basalt" -> SoundType.BASALT;
         case "wart_block" -> SoundType.WART_BLOCK;
         case "netherrack" -> SoundType.NETHERRACK;
         case "nether_bricks" -> SoundType.NETHER_BRICKS;
         case "nether_sprouts" -> SoundType.NETHER_SPROUTS;
         case "nether_ore" -> SoundType.NETHER_ORE;
         case "bone_block" -> SoundType.BONE_BLOCK;
         case "netherite_block" -> SoundType.NETHERITE_BLOCK;
         case "ancient_debris" -> SoundType.ANCIENT_DEBRIS;
         case "lodestone" -> SoundType.LODESTONE;
         case "chain" -> SoundType.CHAIN;
         case "nether_gold_ore" -> SoundType.NETHER_GOLD_ORE;
         case "gilded_blackstone" -> SoundType.GILDED_BLACKSTONE;
         case "candle" -> SoundType.CANDLE;
         case "amethyst" -> SoundType.AMETHYST;
         case "amethyst_cluster" -> SoundType.AMETHYST_CLUSTER;
         case "small_amethyst_bud" -> SoundType.SMALL_AMETHYST_BUD;
         case "medium_amethyst_bud" -> SoundType.MEDIUM_AMETHYST_BUD;
         case "large_amethyst_bud" -> SoundType.LARGE_AMETHYST_BUD;
         case "tuff" -> SoundType.TUFF;
         case "calcite" -> SoundType.CALCITE;
         case "dripstone_block" -> SoundType.DRIPSTONE_BLOCK;
         case "pointed_dripstone" -> SoundType.POINTED_DRIPSTONE;
         case "copper" -> SoundType.COPPER;
         case "cave_vines" -> SoundType.CAVE_VINES;
         case "spore_blossom" -> SoundType.SPORE_BLOSSOM;
         case "azalea" -> SoundType.AZALEA;
         case "flowering_azalea" -> SoundType.FLOWERING_AZALEA;
         case "moss_carpet" -> SoundType.MOSS_CARPET;
         case "pink_petals" -> SoundType.PINK_PETALS;
         case "moss" -> SoundType.MOSS;
         case "big_dripleaf" -> SoundType.BIG_DRIPLEAF;
         case "small_dripleaf" -> SoundType.SMALL_DRIPLEAF;
         case "rooted_dirt" -> SoundType.ROOTED_DIRT;
         case "hanging_roots" -> SoundType.HANGING_ROOTS;
         case "azalea_leaves" -> SoundType.AZALEA_LEAVES;
         case "sculk_sensor" -> SoundType.SCULK_SENSOR;
         case "sculk_catalyst" -> SoundType.SCULK_CATALYST;
         case "sculk" -> SoundType.SCULK;
         case "sculk_vein" -> SoundType.SCULK_VEIN;
         case "sculk_shrieker" -> SoundType.SCULK_SHRIEKER;
         case "glow_lichen" -> SoundType.GLOW_LICHEN;
         case "deepslate" -> SoundType.DEEPSLATE;
         case "deepslate_bricks" -> SoundType.DEEPSLATE_BRICKS;
         case "deepslate_tiles" -> SoundType.DEEPSLATE_TILES;
         case "polished_deepslate" -> SoundType.POLISHED_DEEPSLATE;
         case "froglight" -> SoundType.FROGLIGHT;
         case "frogspawn" -> SoundType.FROGSPAWN;
         case "mangrove_roots" -> SoundType.MANGROVE_ROOTS;
         case "muddy_mangrove_roots" -> SoundType.MUDDY_MANGROVE_ROOTS;
         case "mud" -> SoundType.MUD;
         case "mud_bricks" -> SoundType.MUD_BRICKS;
         case "packed_mud" -> SoundType.PACKED_MUD;
         case "hanging_sing" -> SoundType.HANGING_SIGN;
         case "nether_wood_hanging_sing" -> SoundType.NETHER_WOOD_HANGING_SIGN;
         case "bamboo_wood_hanging_sing" -> SoundType.BAMBOO_WOOD_HANGING_SIGN;
         case "bamboo_wood" -> SoundType.BAMBOO_WOOD;
         case "nether_wood" -> SoundType.NETHER_WOOD;
         case "cherry_wood" -> SoundType.CHERRY_WOOD;
         case "cherry_sapling" -> SoundType.CHERRY_SAPLING;
         case "cherry_leaves" -> SoundType.CHERRY_LEAVES;
         case "cherry_wood_hanging_sing" -> SoundType.CHERRY_WOOD_HANGING_SIGN;
         case "chiseled_bookshelf" -> SoundType.CHISELED_BOOKSHELF;
         case "suspicious_sand" -> SoundType.SUSPICIOUS_SAND;
         case "suspicious_gravel" -> SoundType.SUSPICIOUS_GRAVEL;
         case "decorated_pot" -> SoundType.DECORATED_POT;
         case "decorated_pot_cracked" -> SoundType.DECORATED_POT_CRACKED;
         default -> SoundType.EMPTY;
      };
   }

   private static PushReaction getPushReaction(@Nonnull String name) {
      return switch (name) {
         case "destroy" -> PushReaction.DESTROY;
         case "block" -> PushReaction.BLOCK;
         case "ignore" -> PushReaction.IGNORE;
         case "push_only" -> PushReaction.PUSH_ONLY;
         default -> PushReaction.NORMAL;
      };
   }

   public static Rarity getRrarity(@Nonnull String rarity) {
      return switch (rarity.toLowerCase()) {
         case "uncommon" -> Rarity.UNCOMMON;
         case "rare" -> Rarity.RARE;
         case "epic" -> Rarity.EPIC;
         default -> Rarity.COMMON;
      };
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void registrate(RegisterEvent event, Object name, Object value) {
      Identifier id = name instanceof Identifier ? (Identifier) name : Identifier.parse(String.valueOf(name));
      net.minecraft.core.Registry.register((net.minecraft.core.Registry) event.getRegistry(), id, value);
   }
}