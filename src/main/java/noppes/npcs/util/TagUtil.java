package noppes.npcs.util;

import net.minecraft.nbt.ListTag;

public final class TagUtil {

   private TagUtil() {
   }

   public static int elementType(ListTag list) {
      return list == null || list.isEmpty() ? 0 : list.get(0).getId();
   }
}
