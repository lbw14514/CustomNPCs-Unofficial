package noppes.npcs.util;

import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;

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

   public static ValueInput input(CompoundTag tag, HolderLookup.Provider registries) {
      return TagValueInput.create(ProblemReporter.DISCARDING, registries, tag == null ? new CompoundTag() : tag);
   }

   public static CompoundTag saveEntity(Entity entity) {
      TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.level().registryAccess());
      entity.save(output);
      return output.buildResult();
   }

   // 26.1 实体存档改走 ValueOutput 旧调用点需要写回 CompoundTag
   public static boolean save(Entity entity, CompoundTag tag) {
      TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.level().registryAccess());
      boolean saved = entity.save(output);
      if (saved) { tag.merge(output.buildResult()); }
      return saved;
   }

   public static boolean saveAsPassenger(Entity entity, CompoundTag tag) {
      TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.level().registryAccess());
      boolean saved = entity.saveAsPassenger(output);
      if (saved) { tag.merge(output.buildResult()); }
      return saved;
   }

   public static void saveWithoutId(Entity entity, CompoundTag tag) {
      TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.level().registryAccess());
      entity.saveWithoutId(output);
      tag.merge(output.buildResult());
   }

   public static void load(Entity entity, CompoundTag tag) {
      entity.load(input(tag, entity.level().registryAccess()));
   }

   // 26.1 方块实体读写改 ValueInput 旧 CompoundTag 逻辑整层转换复用
   @SuppressWarnings("deprecation")
   public static CompoundTag toCompound(ValueInput input) {
      return input.read(com.mojang.serialization.MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
   }

   // 26.1 旧 tile.load(CompoundTag) 调用点改走公开入口 loadWithComponents
   public static void loadBlockEntity(BlockEntity tile, CompoundTag tag) {
      HolderLookup.Provider registries = tile.getLevel() != null ? tile.getLevel().registryAccess() : net.minecraft.core.RegistryAccess.EMPTY;
      tile.loadWithComponents(input(tag, registries));
   }

   public static CompoundTag saveBlockEntity(BlockEntity tile) {
      if (tile == null || tile.getLevel() == null) { return new CompoundTag(); }
      return saveBlockEntity(tile, tile.getLevel().registryAccess());
   }

   public static CompoundTag saveBlockEntity(BlockEntity tile, HolderLookup.Provider registries) {
      TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
      tile.saveWithFullMetadata(output);
      return output.buildResult();
   }
}
