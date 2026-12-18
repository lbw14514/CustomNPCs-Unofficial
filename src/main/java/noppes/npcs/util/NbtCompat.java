package noppes.npcs.util;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;

public final class NbtCompat {

   private NbtCompat() {
   }

   public static UUID getUUID(CompoundTag tag, String key) {
      int[] data = tag.getIntArray(key).orElse(null);
      return data == null || data.length != 4 ? null : UUIDUtil.uuidFromIntArray(data);
   }

   public static boolean hasUUID(CompoundTag tag, String key) {
      return getUUID(tag, key) != null;
   }

   public static void putUUID(CompoundTag tag, String key, UUID uuid) {
      tag.put(key, new IntArrayTag(UUIDUtil.uuidToIntArray(uuid)));
   }
}
