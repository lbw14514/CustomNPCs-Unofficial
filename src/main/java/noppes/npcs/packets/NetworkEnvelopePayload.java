package noppes.npcs.packets;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import noppes.npcs.CustomNpcs;

public record NetworkEnvelopePayload(int packetId, byte[] data) implements CustomPacketPayload {

   public static final CustomPacketPayload.Type<NetworkEnvelopePayload> TYPE =
         new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "network_envelope"));

   public static final StreamCodec<RegistryFriendlyByteBuf, NetworkEnvelopePayload> STREAM_CODEC =
         CustomPacketPayload.codec(NetworkEnvelopePayload::write, NetworkEnvelopePayload::new);

   public NetworkEnvelopePayload(RegistryFriendlyByteBuf buf) {
      this(buf.readVarInt(), buf.readByteArray());
   }

   public void write(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(packetId);
      buf.writeByteArray(data);
   }

   @Override
   public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
