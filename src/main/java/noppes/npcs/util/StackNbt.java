package noppes.npcs.util;

import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class StackNbt {

   private StackNbt() {
   }

   public static CompoundTag getTag(ItemStack stack) {
      if (stack == null || stack.isEmpty()) { return new CompoundTag(); }
      return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
   }

   public static boolean hasTag(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.has(DataComponents.CUSTOM_DATA)
            && !stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty();
   }

   public static void setTag(ItemStack stack, CompoundTag tag) {
      if (stack == null) { return; }
      if (tag == null || tag.isEmpty()) {
         stack.remove(DataComponents.CUSTOM_DATA);
      }
      else {
         stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      }
   }

   public static void removeTag(ItemStack stack) {
      if (stack != null) { stack.remove(DataComponents.CUSTOM_DATA); }
   }

   public static void updateTag(ItemStack stack, Consumer<CompoundTag> consumer) {
      if (stack == null) { return; }
      CustomData.update(DataComponents.CUSTOM_DATA, stack, consumer);
   }

   public static CompoundTag save(ItemStack stack) {
      if (stack == null || stack.isEmpty()) { return new CompoundTag(); }
      return ItemStack.CODEC.encodeStart(NbtOps.INSTANCE, stack).result()
            .filter(tag -> tag instanceof CompoundTag)
            .map(tag -> (CompoundTag) tag)
            .orElseGet(CompoundTag::new);
   }

   public static void save(ItemStack stack, CompoundTag target) {
      target.merge(save(stack));
   }

   public static ItemStack load(CompoundTag tag) {
      if (tag == null || tag.isEmpty()) { return ItemStack.EMPTY; }
      return ItemStack.CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(ItemStack.EMPTY);
   }
}
