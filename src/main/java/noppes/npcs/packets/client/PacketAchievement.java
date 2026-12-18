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
   private final Component title;
   private final Component message;
   private final int type;

   // New from Unofficial (BetaZavr)
   // quest progress data:
   private final CompoundTag compound;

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

   @SuppressWarnings("rawtypes")
   @OnlyIn(Dist.CLIENT)
   protected void handle() {
      CustomNpcs.debugData.start("Packets");
      Minecraft minecraft = Minecraft.getInstance();
      MutableComponent showTitle = Component.empty().append(title);
      MutableComponent showMessage = Component.empty().append(message);
      // has quest
      if (compound.contains("questID") && compound.getIntOr("questID", 0) >= 0) {
         IQuest quest = QuestController.instance.get(compound.getIntOr("questID", 0));
         if (quest == null) {
            CustomNpcs.debugData.end("Packets");
            return;
         }
         showTitle = Component.translatable("quest.name")
                 .append(Component.literal(": "))
                 .append(quest.getTitle());
         int[] pr = compound.getIntArray("Progress").orElse(new int[0]);
         if (compound.getStringOr("Type", "").equalsIgnoreCase("craft")) {
            ItemStack item = StackNbt.load(compound.getCompoundOrEmpty("Item"));
            showMessage = (MutableComponent) item.getDisplayName();
         } else {
            showMessage = Component.translatable(compound.getStringOr("TargetName", ""));
         }
         if (pr[0] >= pr[1]) { // is complete
            showMessage.append(Component.literal(" -"));
            showMessage.append(Component.translatable("quest.task." + compound.getStringOr("Type", "") + ".0"));
         } else {
            showMessage.append(Component.literal(" = " + pr[0] + "/" + pr[1]));
         }
      }
      minecraft.getToastManager().addToast(new GuiAchievement(showTitle, showMessage, type));
      CustomNpcs.debugData.end("Packets");
   }

}
