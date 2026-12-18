package noppes.npcs.packets.client;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.controllers.MusicController;
import noppes.npcs.shared.common.PacketBasic;

public class PacketPlayMusic extends PacketBasic {

   protected static int channelId;
   private final Identifier name;
   private final boolean streaming;
   private final boolean looping;

   public PacketPlayMusic(Identifier nameIn, boolean streamingIn, boolean loopingIn) {
      name = nameIn;
      streaming = streamingIn;
      looping = loopingIn;
   }

   public static void encode(PacketPlayMusic msg, FriendlyByteBuf buf) {
      noppes.npcs.util.PacketBufUtil.writeIdentifier(buf, msg.name);
      buf.writeBoolean(msg.streaming);
      buf.writeBoolean(msg.looping);
   }

   public static PacketPlayMusic decode(FriendlyByteBuf buf) {
      return new PacketPlayMusic(noppes.npcs.util.PacketBufUtil.readIdentifier(buf), buf.readBoolean(), buf.readBoolean());
   }

   @Override
   public int getChannelId() { return channelId; }

   @OnlyIn(Dist.CLIENT)
   protected void handle() {
      CustomNpcs.debugData.start("Packets");
      if (streaming) { MusicController.Instance.playStreaming(name, player, looping); }
      else { MusicController.Instance.playMusic(name, player, looping); }
      CustomNpcs.debugData.end("Packets");
   }

}
