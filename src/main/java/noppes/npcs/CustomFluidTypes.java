package noppes.npcs;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundAction;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import noppes.npcs.fluids.CustomFluidType;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.Util;
import noppes.npcs.util.ValueUtil;
import org.joml.Vector3f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.*;
import java.io.File;
import java.util.*;

public class CustomFluidTypes {

    protected static final Map<String, CustomFluidType> fluidTypes = new HashMap<>();

    public static FluidType.Properties getFluidTypeProperty(CompoundTag nbtBlock) {
        CompoundTag nbtType = nbtBlock.getCompoundOrEmpty("FluidType");
        FluidType.Properties property = FluidType.Properties.create()
                .lightLevel(nbtType.contains("lightLevel") ? ValueUtil.correctInt(nbtType.getIntOr("lightLevel", 0), 0, 15) : 0)
                .density(nbtType.contains("density") ? nbtType.getIntOr("density", 0) : 15)
                .density(nbtType.contains("viscosity") ? ValueUtil.correctInt(nbtType.getIntOr("viscosity", 0), 0, Integer.MAX_VALUE) : 5);

        if (nbtType.contains("canPushEntity")) { property.canPushEntity(nbtType.getBooleanOr("canPushEntity", false)); }
        if (nbtType.contains("canSwim")) { property.canSwim(nbtType.getBooleanOr("canSwim", false)); }
        if (nbtType.contains("canDrown")) { property.canDrown(nbtType.getBooleanOr("canDrown", false)); }
        if (nbtType.contains("canExtinguish")) { property.canExtinguish(nbtType.getBooleanOr("canExtinguish", false)); }
        if (nbtType.contains("canConvertToSource")) { property.canConvertToSource(nbtType.getBooleanOr("canConvertToSource", false)); }
        if (nbtType.contains("supportsBoating")) { property.canConvertToSource(nbtType.getBooleanOr("supportsBoating", false)); }
        if (nbtType.contains("canHydrate")) { property.canConvertToSource(nbtType.getBooleanOr("canHydrate", false)); }

        if (nbtType.contains("temperature")) { property.temperature(nbtType.getIntOr("temperature", 0)); }

        if (nbtType.contains("fallDistanceModifier")) { property.fallDistanceModifier(nbtType.getFloatOr("fallDistanceModifier", 0.0f)); }

        if (nbtType.contains("motionScale")) { property.motionScale(nbtType.getDoubleOr("motionScale", 0.0d)); }

        if (nbtType.contains("descriptionId")) { property.descriptionId(nbtType.getStringOr("descriptionId", "")); }
        if (nbtType.contains("pathType")) {
            property.pathType(getBlockPathType(nbtType.getStringOr("pathType", ""), PathType.WATER));
        }
        if (nbtType.contains("adjacentPathType")) {
            property.adjacentPathType(getBlockPathType(nbtType.getStringOr("adjacentPathType", ""), PathType.WATER_BORDER));
        }
        if (nbtType.contains("drinkSound")) {
            property.sound(SoundAction.get("drink"), Objects.requireNonNullElse(BuiltInRegistries.SOUND_EVENT
                    .getValue(Identifier.parse(nbtType.getStringOr("drinkSound", ""))), SoundEvents.GENERIC_DRINK.value()));
        }
        else { property.sound(SoundAction.get("drink"), SoundEvents.GENERIC_DRINK.value()); }
        if (nbtType.contains("bucket_fill")) {
            @Nullable SoundEvent se = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbtType.getStringOr("bucket_fill", "")));
            if (se != null) { property.sound(SoundActions.BUCKET_FILL, se); }
        }
        if (nbtType.contains("bucket_empty")) {
            @Nullable SoundEvent se = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbtType.getStringOr("bucket_empty", "")));
            if (se != null) { property.sound(SoundActions.BUCKET_EMPTY, se); }
        }
        if (nbtType.contains("fluid_vaporize")) {
            @Nullable SoundEvent se = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(nbtType.getStringOr("fluid_vaporize", "")));
            if (se != null) { property.sound(SoundActions.FLUID_VAPORIZE, se); }
        }
        if (nbtType.contains("rarity")) { property.rarity(CustomBlocks.getRrarity(nbtType.getStringOr("rarity", ""))); }
        return property;
    }

    private static @Nonnull PathType getBlockPathType(@Nonnull String pathType, @Nonnull PathType base) {
        return switch (pathType.toLowerCase()) {
            case "blocked" -> PathType.BLOCKED;
            case "open" -> PathType.OPEN;
            case "walkable" -> PathType.WALKABLE;
            case "walkable_door" -> PathType.WALKABLE_DOOR;
            case "trapdoor" -> PathType.TRAPDOOR;
            case "powder_snow" -> PathType.POWDER_SNOW;
            // 2026-12-19 26.1 枚举改名，按旧语义映射：站上粉雪为 ON_TOP_OF_POWDER_SNOW
            case "danger_powder_snow" -> PathType.ON_TOP_OF_POWDER_SNOW;
            case "fence" -> PathType.FENCE;
            case "lava" -> PathType.LAVA;
            case "water_border" -> PathType.WATER_BORDER;
            case "rail" -> PathType.RAIL;
            case "unpassable_rail" -> PathType.UNPASSABLE_RAIL;
            // 旧 DANGER_* 是邻格危险（代价 8），DAMAGE_* 是本体伤害（火 16、其他 -1）
            case "danger_fire" -> PathType.FIRE_IN_NEIGHBOR;
            case "damage_fire" -> PathType.FIRE;
            case "danger_other" -> PathType.DAMAGING_IN_NEIGHBOR;
            case "damage_other" -> PathType.DAMAGING;
            case "door_open" -> PathType.DOOR_OPEN;
            case "door_wood_closed" -> PathType.DOOR_WOOD_CLOSED;
            case "door_iron_closed" -> PathType.DOOR_IRON_CLOSED;
            case "breach" -> PathType.BREACH;
            case "leaves" -> PathType.LEAVES;
            case "sticky_honey" -> PathType.STICKY_HONEY;
            case "cocoa" -> PathType.COCOA;
            case "damage_cautious" -> PathType.DAMAGE_CAUTIOUS;
            case "water" -> PathType.WATER;
            default -> base;
        };
    }

    public static void registerFluidTypes(RegisterEvent event) {
        File blocksFile = new File(CustomNpcs.Dir, "custom_blocks.js");
        CompoundTag nbtBlocks = CustomBlocks.getBlocksNbt(blocksFile);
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
                if (!fluidTypes.containsKey(location.getPath())) { // register fluid type
                    CompoundTag nbtType = nbtBlock.getCompoundOrEmpty("FluidType");
                    Color c = new Color(nbtType.contains("fogColor") ? nbtType.getIntOr("fogColor", 0) : 0xFF822BD9, true);
                    String textureName = name.substring("custom_fluid_".length());
                    CustomFluidType fluidType = new CustomFluidType(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "block/" + textureName + "_still"),
                            Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "block/" + textureName + "_flow"),
                            Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "block/" + textureName),
                            nbtType.contains("tintColor") ? nbtType.getIntOr("tintColor", 0) : 0xFF822BD9,
                            new Vector3f((float) c.getRed() / 255.0F, (float) c.getGreen() / 255.0F, (float) c.getBlue() / 255.0F),
                            getFluidTypeProperty(nbtBlock), nbtBlock);
                    LogWriter.debug("Load Custom FluidType: " + location);
                    event.register(NeoForgeRegistries.Keys.FLUID_TYPES, location, () -> fluidType);
                    fluidTypes.put(location.getPath(), fluidType);
                }
            } // Liquid
            if (nbtBlock.getBooleanOr("CreateDefaultFiles", false)) {
                nbtBlock.remove("CreateDefaultFiles");
                resave = true;
            }
        }
        if (resave) { Util.instance.saveFile(blocksFile, nbtBlocks); }
    }

    public static @Nullable CustomFluidType getFluidType(Identifier location) {
        return location == null || !location.getNamespace().equals(CustomNpcs.MODID) ? null : fluidTypes.get(location.getPath());
    }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void registrate(RegisterEvent event, Object name, Object value) {
      Identifier id = name instanceof Identifier ? (Identifier) name : Identifier.parse(String.valueOf(name));
      net.minecraft.core.Registry.register((net.minecraft.core.Registry) event.getRegistry(), id, value);
   }
}
