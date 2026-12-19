package noppes.npcs.items;

import net.minecraft.world.item.Item;

public class ItemMounter extends Item {

   public ItemMounter() {
      super((new Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", "npcmounter")))).stacksTo(1));
   }

}
