package noppes.npcs.packets.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.shared.common.PacketBasic;
import noppes.npcs.shared.common.util.LogWriter;

public class PacketNpcVisibleTrue extends PacketBasic {

   protected static int channelId;
   private final ClientboundAddEntityPacket pkt;
   private final int id;

   public PacketNpcVisibleTrue(Entity entity) {
      id = entity.getId();
      ClientboundAddEntityPacket p = null;
      try { p = new ClientboundAddEntityPacket(entity, 0, entity.blockPosition()); }
      catch (Exception e) { LogWriter.error(e); }
      pkt = p;
   }

   public PacketNpcVisibleTrue(int idIn, ClientboundAddEntityPacket pktIn) {
      id = idIn;
      pkt = pktIn;
   }

   public static void encode(PacketNpcVisibleTrue msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.id);
      if (msg.pkt != null && buf instanceof RegistryFriendlyByteBuf regBuf) {
         ClientboundAddEntityPacket.STREAM_CODEC.encode(regBuf, msg.pkt);
      }
   }

   public static PacketNpcVisibleTrue decode(FriendlyByteBuf buf) {
      ClientboundAddEntityPacket pkt = buf instanceof RegistryFriendlyByteBuf regBuf ? ClientboundAddEntityPacket.STREAM_CODEC.decode(regBuf) : null;
      return new PacketNpcVisibleTrue(buf.readInt(), pkt);
   }

   @Override
   public int getChannelId() { return channelId; }

   @OnlyIn(Dist.CLIENT)
   protected void handle() {
      CustomNpcs.debugData.start("Packets");
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.level.getEntity(id) == null && pkt != null && minecraft.getConnection() != null) {
         minecraft.getConnection().handleAddEntity(pkt);
      }
      CustomNpcs.debugData.end("Packets");
   }
}
