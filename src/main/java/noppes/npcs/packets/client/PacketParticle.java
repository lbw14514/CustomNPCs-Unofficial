package noppes.npcs.packets.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.shared.common.PacketBasic;

public class PacketParticle extends PacketBasic {

   protected static int channelId;
   final double posX;
   final double posY;
   final double posZ;
   final float height;
   final float width;
   final String name;

   public PacketParticle(double x, double y, double z, float heightIn, float widthIn, String nameIn) {
      posX = x;
      posY = y;
      posZ = z;
      height = heightIn;
      width = widthIn;
      name = nameIn;
   }

   public static void encode(PacketParticle msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.posX);
      buf.writeDouble(msg.posY);
      buf.writeDouble(msg.posZ);
      buf.writeFloat(msg.height);
      buf.writeFloat(msg.width);
      buf.writeUtf(msg.name);
   }

   public static PacketParticle decode(FriendlyByteBuf buf) {
      return new PacketParticle(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readUtf());
   }

   @Override
   public int getChannelId() { return channelId; }

   @Override
   protected void handle() {
      ClientPacketHandler.handleParticle(this);
   }
}
