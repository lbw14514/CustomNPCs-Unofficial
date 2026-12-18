package noppes.npcs.util;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class PacketBufUtil {

   private PacketBufUtil() {
   }

   private static RegistryFriendlyByteBuf reg(FriendlyByteBuf buf) {
      if (buf instanceof RegistryFriendlyByteBuf registryBuf) { return registryBuf; }
      throw new IllegalStateException("Packet buffer is not RegistryFriendlyByteBuf");
   }

   public static void writeComponent(FriendlyByteBuf buf, Component component) {
      ComponentSerialization.TRUSTED_STREAM_CODEC.encode(reg(buf), component == null ? Component.empty() : component);
   }

   public static Component readComponent(FriendlyByteBuf buf) {
      return ComponentSerialization.TRUSTED_STREAM_CODEC.decode(reg(buf));
   }

   public static void writeItem(FriendlyByteBuf buf, ItemStack stack) {
      ItemStack.OPTIONAL_STREAM_CODEC.encode(reg(buf), stack == null ? ItemStack.EMPTY : stack);
   }

   public static ItemStack readItem(FriendlyByteBuf buf) {
      return ItemStack.OPTIONAL_STREAM_CODEC.decode(reg(buf));
   }

   public static void writeIdentifier(FriendlyByteBuf buf, Identifier id) {
      Identifier.STREAM_CODEC.encode(buf, id);
   }

   public static Identifier readIdentifier(FriendlyByteBuf buf) {
      return Identifier.STREAM_CODEC.decode(buf);
   }
}
