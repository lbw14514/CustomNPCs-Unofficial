package noppes.npcs.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

public final class ArmorCompat {

   private ArmorCompat() {
   }

   public static EquipmentSlot armorSlot(ItemStack stack) {
      if (stack == null || stack.isEmpty()) { return null; }
      Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
      if (equippable == null) { return null; }
      return switch (equippable.slot()) {
         case HEAD, CHEST, LEGS, FEET -> equippable.slot();
         default -> null;
      };
   }

   public static boolean isArmor(ItemStack stack) {
      return armorSlot(stack) != null;
   }

   public static double armorValue(ItemStack stack) {
      if (stack == null) { return 0.0D; }
      double value = 0.0D;
      ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
      for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
         if (entry.attribute().value() == net.minecraft.world.entity.ai.attributes.Attributes.ARMOR.value()) {
            value += entry.modifier().amount();
         }
      }
      return value;
   }

   public static String armorMaterial(ItemStack stack) {
      if (stack == null) { return ""; }
      Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
      if (equippable == null) { return ""; }
      Identifier ignored = null;
      return equippable.assetId().map(key -> key.identifier().toString()).orElse("");
   }
}
