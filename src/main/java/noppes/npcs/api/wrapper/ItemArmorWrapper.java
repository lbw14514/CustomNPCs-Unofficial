package noppes.npcs.api.wrapper;

import net.minecraft.world.item.ItemStack;
import noppes.npcs.api.constants.ItemType;
import noppes.npcs.api.item.IItemArmor;

public class ItemArmorWrapper extends ItemStackWrapper implements IItemArmor {

   protected ItemStack stack;

   protected ItemArmorWrapper(ItemStack item) {
      super(item);
      this.stack = item;
   }

   @Override
   public int getType() { return ItemType.ARMOR.get(); }

   @Override
   public int getArmorSlot() { net.minecraft.world.entity.EquipmentSlot slot = noppes.npcs.util.ArmorCompat.armorSlot(stack); return slot == null ? 0 : slot.getIndex(); }

   @Override
   public String getArmorMaterial() { return noppes.npcs.util.ArmorCompat.armorMaterial(stack); }

}
