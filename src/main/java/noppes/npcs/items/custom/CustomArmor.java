package noppes.npcs.items.custom;

import noppes.npcs.util.StackNbt;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NoppesUtilPlayer;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.constants.EnumParts;
import noppes.npcs.mixin.world.item.IArmorItemMixin;
import noppes.npcs.mixin.world.item.IItemMixin;
import noppes.npcs.util.Util;
import org.joml.Vector3f;

import javax.annotation.Nonnull;
import java.util.*;

public class CustomArmor extends ArmorItem implements ICustomElement {

    public static @Nonnull ArmorMaterials getMaterialArmor(@Nonnull String materialName) {
        return switch (materialName.toLowerCase()) {
            case "diamond" -> ArmorMaterials.DIAMOND;
            case "chain" -> ArmorMaterials.CHAIN;
            case "iron" -> ArmorMaterials.IRON;
            case "gold" -> ArmorMaterials.GOLD;
            case "turtle" -> ArmorMaterials.TURTLE;
            case "netherite" -> ArmorMaterials.NETHERITE;
            default -> ArmorMaterials.LEATHER;
        };
    }

    public static @Nonnull Type getSlotEquipment(@Nonnull String slotName) {
        return switch (slotName.toLowerCase()) {
            case "head" -> Type.HELMET;
            case "chest" -> Type.CHESTPLATE;
            case "legs" -> Type.LEGGINGS;
            default -> Type.BOOTS;
        };
    }


    protected final Multimap<Attribute, AttributeModifier> defaultModifiers;
    protected final Map<EnumParts, List<String>> parts = new HashMap<>();
    protected final Map<ItemDisplayContext, ItemTransform> cameraData = new HashMap<>();
    protected final @Nonnull CompoundTag nbtData;
    protected final ItemStack repairItemStack;
    protected final int enchantability;

    public Identifier objModel = null;

    public CustomArmor(@Nonnull ArmorMaterial armorMaterial, @Nonnull Type itemType, @Nonnull Item.Properties properties,
                       int maxStDam, int damReAmt, int enchantabilityIn, float knockback, float tough, @Nonnull CompoundTag nbtItem) {
        super(armorMaterial, itemType, properties);
        nbtData = nbtItem;

        if (maxStDam > 1) { ((IItemMixin) this).setMaxDamage(maxStDam); }
        if (damReAmt > 0) { ((IArmorItemMixin) this).setDefense(damReAmt); }
        if (tough > 0.0f) { ((IArmorItemMixin) this).setToughness(tough); }
        if (enchantabilityIn > 0) { enchantability = enchantabilityIn; }
        else { enchantability = armorMaterial.getEnchantmentValue(); }
        if (nbtItem.contains("RepairItem")) { repairItemStack = StackNbt.load(nbtItem.getCompoundOrEmpty("RepairItem")); }
        else { repairItemStack = null; }
        if (knockback > 0) { ((IArmorItemMixin) this).setKnockbackResistance(knockback); }
        if (nbtData.contains("OBJData")) {
            CompoundTag data = nbtData.getCompoundOrEmpty("OBJData");
            ListTag tagList = data.getListOrEmpty("Head Mesh Names");
            List<String> listHead = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listHead.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.HEAD, listHead);
            tagList = data.getListOrEmpty("Body Mesh Names");
            List<String> listBody = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listBody.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.BODY, listBody);
            tagList = data.getListOrEmpty("Arm Right Mesh Names");
            List<String> listArmRight = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listArmRight.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.ARM_RIGHT, listArmRight);
            tagList = data.getListOrEmpty("Wrist Right Mesh Names");
            List<String> listWristRight = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listWristRight.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.WRIST_RIGHT, listWristRight);
            tagList = data.getListOrEmpty("Arm Left Mesh Names");
            List<String> listArmLeft = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listArmLeft.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.ARM_LEFT, listArmLeft);
            tagList = data.getListOrEmpty("Wrist Left Mesh Names");
            List<String> listWristLeft = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listWristLeft.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.WRIST_LEFT, listWristLeft);
            tagList = data.getListOrEmpty("Belt Mesh Names");
            List<String> listBelt = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listBelt.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.BELT, listBelt);
            tagList = data.getListOrEmpty("Leg Right Mesh Names");
            List<String> listLegRight = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listLegRight.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.LEG_RIGHT, listLegRight);
            tagList = data.getListOrEmpty("Foot Right Mesh Names");
            List<String> listFootRight = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listFootRight.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.FOOT_RIGHT, listFootRight);
            tagList = data.getListOrEmpty("Leg Left Mesh Names");
            List<String> listLegLeft = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listLegLeft.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.LEG_LEFT, listLegLeft);
            tagList = data.getListOrEmpty("Foot Left Mesh Names");
            List<String> listFootLeft = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listFootLeft.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.FOOT_LEFT, listFootLeft);
            tagList = data.getListOrEmpty("Boot Right Mesh Names");
            List<String> listBootRight = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listBootRight.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.FEET_RIGHT, listBootRight);
            tagList = data.getListOrEmpty("Boot Left Mesh Names");
            List<String> listBootLeft = new ArrayList<>();
            for (int i = 0; i < tagList.size(); i++) { listBootLeft.add(tagList.getStringOr(i, "")); }
            parts.put(EnumParts.FEET_LEFT, listBootLeft);
            objModel = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "models/armor/" + nbtItem.getStringOr("RegistryName", "") + ".obj");
            if (Util.instance.getSide() == Dist.CLIENT) { createCameraData(); }
        }

        // vanilla
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        UUID uuid = IArmorItemMixin.getArmorModifiers().get(itemType);
        builder.put(Attributes.ARMOR, new AttributeModifier(uuid, "Armor modifier", ((IArmorItemMixin) this).defense(), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(uuid, "Armor toughness", ((IArmorItemMixin) this).toughness(), AttributeModifier.Operation.ADDITION));
        if (knockbackResistance > 0) {
            builder.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(uuid, "Armor knockback resistance", knockbackResistance, AttributeModifier.Operation.ADDITION));
        }
        defaultModifiers = builder.build();
    }

    public List<String> getMeshNames(EnumParts slot) {
        if (parts.containsKey(slot)) { return parts.get(slot); }
        return new ArrayList<>();
    }

    private void createCameraData() {
        cameraData.clear();
        CompoundTag display = nbtData.contains("Display") ? nbtData.getCompoundOrEmpty("Display") : new CompoundTag();
        CompoundTag head = display.contains("HEAD") ? nbtData.getCompoundOrEmpty("HEAD") : new CompoundTag();
        CompoundTag chest = display.contains("CHEST") ? nbtData.getCompoundOrEmpty("CHEST") : new CompoundTag();
        CompoundTag legs = display.contains("LEGS") ? nbtData.getCompoundOrEmpty("LEGS") : new CompoundTag();
        CompoundTag feet = display.contains("FEET") ? nbtData.getCompoundOrEmpty("FEET") : new CompoundTag();
        for (ItemDisplayContext transformType : ItemDisplayContext.values()) {
            Vector3f rotation = new Vector3f();
            Vector3f translation = new Vector3f();
            Vector3f scale = new Vector3f(1.0f, 1.0f, 1.0f);
            switch(transformType) {
                case THIRD_PERSON_LEFT_HAND: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("thirdperson_lefthand")) {
                                translation.z = 0.5f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("thirdperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("thirdperson_lefthand")) {
                                translation.x = -0.15f;
                                translation.y = 0.35f;
                                translation.z = 0.5f;
                                scale.x = 0.65f;
                                scale.y = 0.65f;
                                scale.z = 0.65f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("thirdperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("thirdperson_lefthand")) {
                                rotation.x = 90.0f;
                                rotation.y = 180.0f;
                                translation.x = 1.15f;
                                translation.y = 0.5f;
                                translation.z = 0.5f;
                                scale.x = 0.65f;
                                scale.y = 0.65f;
                                scale.z = 0.65f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("thirdperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: {
                            if (!head.contains("thirdperson_lefthand")) {
                                rotation.y = 180.0f;
                                translation.x = 1.0f;
                                translation.y = -0.375f;
                                translation.z = 0.5f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, head.getCompoundOrEmpty("thirdperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                    }
                    break;
                }
                case THIRD_PERSON_RIGHT_HAND: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("thirdperson_righthand")) {
                                translation.x = 0.5f;
                                translation.z = 0.5f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("thirdperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("thirdperson_righthand")) {
                                translation.x = 0.5f;
                                translation.y = 0.35f;
                                translation.z = 0.5f;
                                scale.x = 0.65f;
                                scale.y = 0.65f;
                                scale.z = 0.65f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("thirdperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("firstperson_righthand")) {
                                rotation.x = 90.0f;
                                rotation.y = 180.0f;
                                translation.x = 0.5f;
                                translation.y = 0.5f;
                                translation.z = 0.5f;
                                scale.x = 0.65f;
                                scale.y = 0.65f;
                                scale.z = 0.65f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("firstperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: {
                            if (!head.contains("thirdperson_righthand")) {
                                rotation.y = 180.0f;
                                translation.x = 0.5f;
                                translation.y = -0.375f;
                                translation.z = 0.5f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, head.getCompoundOrEmpty("thirdperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                    }
                    break;
                }
                case FIRST_PERSON_LEFT_HAND: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("firstperson_lefthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.57f;
                                translation.y = 0.1f;
                                translation.z = -0.085f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("firstperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("firstperson_lefthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.65f;
                                translation.y = 0.4f;
                                translation.z = -0.085f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("firstperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("firstperson_lefthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.72f;
                                translation.y = 0.435f;
                                translation.z = -0.585f;
                                scale.x = 0.85f;
                                scale.y = 0.85f;
                                scale.z = 0.85f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("firstperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: {
                            if (!head.contains("firstperson_lefthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.57f;
                                translation.y = -0.225f;
                                translation.z = -0.085f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, head.getCompoundOrEmpty("firstperson_lefthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                    }
                    break;
                }
                case FIRST_PERSON_RIGHT_HAND: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("firstperson_righthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.85f;
                                translation.y = -0.1f;
                                translation.z = 0.2f;
                                scale.x = 0.6f;
                                scale.y = 0.6f;
                                scale.z = 0.6f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("firstperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("firstperson_righthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.95f;
                                translation.y = 0.25f;
                                translation.z = 0.2f;
                                scale.x = 0.6f;
                                scale.y = 0.6f;
                                scale.z = 0.6f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("firstperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("firstperson_righthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.95f;
                                translation.y = 0.4f;
                                translation.z = 0.2f;
                                scale.x = 0.85f;
                                scale.y = 0.85f;
                                scale.z = 0.85f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("firstperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: {
                            if (!head.contains("firstperson_righthand")) {
                                rotation.y = 280.0f;
                                translation.x = 0.85f;
                                translation.y = -0.5f;
                                translation.z = 0.2f;
                                scale.x = 0.6f;
                                scale.y = 0.6f;
                                scale.z = 0.6f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, head.getCompoundOrEmpty("firstperson_righthand"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                    }
                    break;
                }
                case HEAD: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("head")) {
                                rotation.x = 270.0f;
                                translation.x = 0.5f;
                                translation.y = 1.0f;
                                translation.z = 1.65f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("head"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("head")) {
                                rotation.x = 270.0f;
                                translation.x = 0.5f;
                                translation.y = 1.0f;
                                translation.z = 1.0f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("head"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("head")) {
                                rotation.y = 180.0f;
                                translation.x = 0.5f;
                                translation.y = 0.925f;
                                translation.z = 0.4f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("head"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: { break; }
                    }
                    break;
                }
                case GUI: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("gui")) {
                                rotation.x = 30.0f;
                                rotation.y = 45.0f;
                                translation.x = 0.49f;
                                translation.y = -0.41f;
                                scale.x = 0.9f;
                                scale.y = 0.9f;
                                scale.z = 0.9f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("gui"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("gui")) {
                                rotation.x = 30.0f;
                                rotation.y = 45.0f;
                                translation.x = 0.5f;
                                translation.y = 0.05f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("gui"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("gui")) {
                                rotation.x = 30.0f;
                                rotation.y = 45.0f;
                                translation.x = 0.5f;
                                translation.y = 0.3f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("gui"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: {
                            if (!head.contains("gui")) {
                                rotation.x = 30.0f;
                                rotation.y = 45.0f;
                                translation.x = 0.5f;
                                translation.y = -1.0f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, head.getCompoundOrEmpty("gui"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                    }
                    break;
                }
                case GROUND: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("ground")) {
                                translation.x = 0.5f;
                                translation.z = 0.5f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("ground"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("ground")) {
                                translation.x = 0.5f;
                                translation.y = 0.25f;
                                translation.z = 0.5f;
                                scale.x = 0.6f;
                                scale.y = 0.6f;
                                scale.z = 0.6f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("ground"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("ground")) {
                                translation.x = 0.5f;
                                translation.y = 0.35f;
                                translation.z = 0.5f;
                                scale.x = 0.65f;
                                scale.y = 0.65f;
                                scale.z = 0.65f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("ground"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: {
                            if (!head.contains("ground")) {
                                translation.x = 0.5f;
                                translation.y = -0.375f;
                                translation.z = 0.5f;
                                scale.x = 0.5f;
                                scale.y = 0.5f;
                                scale.z = 0.5f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, head.getCompoundOrEmpty("ground"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                    }
                    break;
                }
                case FIXED: {
                    switch(getType()) {
                        case CHESTPLATE: {
                            if (!chest.contains("fixed")) {
                                rotation.y = 180.0f;
                                translation.x = 0.5f;
                                translation.y = -0.65f;
                                translation.z = 0.45f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, chest.getCompoundOrEmpty("fixed"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case LEGGINGS: {
                            if (!legs.contains("fixed")) {
                                rotation.y = 180.0f;
                                translation.x = 0.5f;
                                translation.y = 0.05f;
                                translation.z = 0.475f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, legs.getCompoundOrEmpty("fixed"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        case BOOTS: {
                            if (!feet.contains("fixed")) {
                                rotation.y = 180.0f;
                                translation.x = 0.5f;
                                translation.y = 0.2f;
                                translation.z = 0.475f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, feet.getCompoundOrEmpty("fixed"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                        default: {
                            if (!head.contains("fixed")) {
                                rotation.y = 180.0f;
                                translation.x = 0.5f;
                                translation.y = -0.85f;
                                translation.z = 0.4f;
                                scale.x = 0.75f;
                                scale.y = 0.75f;
                                scale.z = 0.75f;
                            } else {
                                Vector3f[] data = setOptional(rotation, translation, scale, head.getCompoundOrEmpty("fixed"));
                                rotation = data[0];
                                translation = data[1];
                                scale = data[2];
                            }
                            break;
                        }
                    }
                    break;
                }
                default: { break; } // NONE
            }
            cameraData.put(transformType, new ItemTransform(rotation, translation, scale));
        }
    }

    private Vector3f[] setOptional(Vector3f rotation, Vector3f translation, Vector3f scale, CompoundTag compound) {
        if (compound.contains("rotation")) {
            ListTag list = compound.getListOrEmpty("rotation");
            if (!list.isEmpty()) { rotation.x = list.getFloatOr(0, 0.0f); }
            if (list.size() > 1) { rotation.y = list.getFloatOr(1, 0.0f); }
            if (list.size() > 2) { rotation.z = list.getFloatOr(2, 0.0f); }
        }
        if (compound.contains("translation")) {
            ListTag list = compound.getListOrEmpty("translation");
            if (!list.isEmpty()) { translation.x = list.getFloatOr(0, 0.0f); }
            if (list.size() > 1) { translation.y = list.getFloatOr(1, 0.0f); }
            if (list.size() > 2) { translation.z = list.getFloatOr(2, 0.0f); }
        }
        if (compound.contains("scale")) {
            ListTag list = compound.getListOrEmpty("scale");
            if (!list.isEmpty()) { scale.x = list.getFloatOr(0, 0.0f); }
            if (list.size() > 1) { scale.y = list.getFloatOr(1, 0.0f); }
            if (list.size() > 2) { scale.z = list.getFloatOr(2, 0.0f); }
        }
        return new Vector3f[] { rotation, translation, scale };
    }

    public ItemTransform getOptional(ItemDisplayContext transformType) { return cameraData.get(transformType); }

    @Override
    public int getEnchantmentValue() { return enchantability; }

    @Override
    public @Nonnull Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(@Nonnull EquipmentSlot slot) {
        return slot == type.getSlot() ? defaultModifiers : ImmutableMultimap.of();
    }

    @Override
    public boolean isValidRepairItem(@Nonnull ItemStack armorStack, @Nonnull ItemStack repairStack) {
        if (repairItemStack != null) {
            return NoppesUtilPlayer.compareItems(repairItemStack, repairStack, false, false);
        }
        return super.isValidRepairItem(armorStack, repairStack);
    }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("ItemType")) { return nbtData.getByteOr("ItemType", (byte) 0); }
        return 3;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }

}
