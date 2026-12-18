package noppes.npcs.shared.common;

import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public abstract class PacketBasic {

   public Player player;

   public static void handle(PacketBasic parent, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow() == PacketFlow.CLIENTBOUND) {
            parent.player = context.player();
            parent.handle();
         }
      });
   }

   public abstract int getChannelId();

   protected abstract void handle();

}
