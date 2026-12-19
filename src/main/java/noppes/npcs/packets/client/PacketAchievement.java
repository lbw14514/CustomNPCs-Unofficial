package noppes.npcs.packets.client;

import noppes.npcs.util.StackNbt;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.handler.data.IQuest;
import noppes.npcs.client.gui.GuiAchievement;
import noppes.npcs.controllers.QuestController;
import noppes.npcs.shared.common.PacketBasic;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.Util;

import java.lang.reflect.Field;
import java.util.List;

public class PacketAchievement extends PacketBasic {

   protected static int channelId;
   final Component title;
   final Component message;
   final int type;

   // New from Unofficial (BetaZavr)
   // quest progress data:
   final CompoundTag compound;

   public PacketAchievement(Component titleIn, Component messageIn, int typeIn, CompoundTag compoundIn) {
      title = titleIn;
      message = messageIn;
      type = typeIn;
      compound = compoundIn;
   }

   public static void encode(PacketAchievement msg, FriendlyByteBuf buf) {
      noppes.npcs.util.PacketBufUtil.writeComponent(buf, msg.title);
      noppes.npcs.util.PacketBufUtil.writeComponent(buf, msg.message);
      buf.writeInt(msg.type);
      buf.writeNbt(msg.compound);
   }

   public static PacketAchievement decode(FriendlyByteBuf buf) {
      return new PacketAchievement(noppes.npcs.util.PacketBufUtil.readComponent(buf), noppes.npcs.util.PacketBufUtil.readComponent(buf), buf.readInt(), (CompoundTag) buf.readNbt());
   }

   @Override
   public int getChannelId() { return channelId; }

   @Override
   protected void handle() {
      ClientPacketHandler.handleAchievement(this);
   }
}
